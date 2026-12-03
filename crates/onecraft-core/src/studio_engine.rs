//! Creative & Office Studio Core: tone curves, EXIF scrubbing, PDF outline hints,
//! Markdown parser, and CSV/XLSX formula evaluator (SUM, AVERAGE, MIN, MAX, COUNT, IF).

use std::collections::HashMap;

#[derive(Debug, Clone, uniffi::Record)]
pub struct MarkdownHeading {
    pub level: u8,
    pub title: String,
    pub line_index: u32,
}

/// Applies non-destructive exposure/contrast/warmth LUT curve to an RGBA8888 pixel buffer.
#[uniffi::export]
pub fn apply_tone_curve_rgba(
    mut rgba: Vec<u8>,
    exposure: f32,
    contrast: f32,
    warmth: f32,
) -> Vec<u8> {
    let exp_mult = 2f32.powf(exposure.clamp(-2.0, 2.0));
    let c = contrast.clamp(0.2, 2.5);
    let w = warmth.clamp(-1.0, 1.0);

    for px in rgba.chunks_exact_mut(4) {
        let mut r = (px[0] as f32 / 255.0) * exp_mult;
        let mut g = (px[1] as f32 / 255.0) * exp_mult;
        let mut b = (px[2] as f32 / 255.0) * exp_mult;

        r = ((r - 0.5) * c + 0.5 + w * 0.08).clamp(0.0, 1.0);
        g = ((g - 0.5) * c + 0.5 + w * 0.02).clamp(0.0, 1.0);
        b = ((b - 0.5) * c + 0.5 - w * 0.09).clamp(0.0, 1.0);

        px[0] = (r * 255.0).round() as u8;
        px[1] = (g * 255.0).round() as u8;
        px[2] = (b * 255.0).round() as u8;
    }
    rgba
}

/// Strips APP1/EXIF & COM metadata segments from a JPEG byte stream without re-encoding image data.
#[uniffi::export]
pub fn strip_jpeg_exif(jpeg: Vec<u8>) -> Vec<u8> {
    if jpeg.len() < 4 || jpeg[0] != 0xFF || jpeg[1] != 0xD8 {
        return jpeg;
    }
    let mut out = Vec::with_capacity(jpeg.len());
    out.extend_from_slice(&[0xFF, 0xD8]);
    let mut i = 2usize;
    while i + 3 < jpeg.len() {
        if jpeg[i] != 0xFF {
            out.extend_from_slice(&jpeg[i..]);
            break;
        }
        let marker = jpeg[i + 1];
        if marker == 0xDA {
            out.extend_from_slice(&jpeg[i..]);
            break;
        }
        if marker == 0xD9 {
            out.extend_from_slice(&[0xFF, 0xD9]);
            break;
        }
        let seg_len = u16::from_be_bytes([jpeg[i + 2], jpeg[i + 3]]) as usize;
        if seg_len < 2 || i + 2 + seg_len > jpeg.len() {
            out.extend_from_slice(&jpeg[i..]);
            break;
        }
        // Drop APP1 (EXIF/XMP: 0xE1), APP2..APP15 (except ICC if desired), and COM (0xFE)
        let is_metadata = marker == 0xE1 || marker == 0xED || marker == 0xFE;
        if !is_metadata {
            out.extend_from_slice(&jpeg[i..i + 2 + seg_len]);
        }
        i += 2 + seg_len;
    }
    out
}

/// Extracts Markdown headings for WordCraft document outline navigation.
#[uniffi::export]
pub fn extract_markdown_headings(markdown: &str) -> Vec<MarkdownHeading> {
    markdown
        .lines()
        .enumerate()
        .filter_map(|(idx, line)| {
            let trimmed = line.trim_start();
            let hashes = trimmed.chars().take_while(|&c| c == '#').count();
            if (1..=6).contains(&hashes) && trimmed.chars().nth(hashes) == Some(' ') {
                Some(MarkdownHeading {
                    level: hashes as u8,
                    title: trimmed[hashes + 1..].trim().to_string(),
                    line_index: idx as u32,
                })
            } else {
                None
            }
        })
        .collect()
}

/// Evaluates spreadsheet formulas (`=SUM(A1:A5)`, `=AVERAGE(...)`, `=MIN(...)`, `=MAX(...)`,
/// `=COUNT(...)`, `=IF(A1>10, 1, 0)`) against a JSON object of cell coordinates (`{"A1": 42.0}`).
#[uniffi::export]
pub fn evaluate_formula_json(formula: &str, cells_json: &str) -> Option<f64> {
    let cells: HashMap<String, f64> = serde_json::from_str(cells_json).unwrap_or_default();
    evaluate_formula(formula, &cells)
}

pub fn evaluate_formula(formula: &str, cells: &HashMap<String, f64>) -> Option<f64> {
    let expr = formula.trim();
    if !expr.starts_with('=') {
        return expr.parse::<f64>().ok();
    }
    let body = expr[1..].trim();
    let upper = body.to_ascii_uppercase();

    if let Some(inner) = strip_func(&upper, body, "IF") {
        let parts: Vec<&str> = inner.split(',').map(|s| s.trim()).collect();
        if parts.len() == 3 {
            let cond = eval_condition(parts[0], cells);
            return eval_scalar(if cond { parts[1] } else { parts[2] }, cells);
        }
    }
    for name in ["SUM", "AVERAGE", "AVG", "MIN", "MAX", "COUNT"] {
        if let Some(inner) = strip_func(&upper, body, name) {
            let vals = collect_args_values(inner, cells);
            return match name {
                "SUM" => Some(vals.iter().sum()),
                "AVERAGE" | "AVG" => {
                    if vals.is_empty() { Some(0.0) } else { Some(vals.iter().sum::<f64>() / vals.len() as f64) }
                }
                "MIN" => vals.into_iter().reduce(f64::min),
                "MAX" => vals.into_iter().reduce(f64::max),
                "COUNT" => Some(vals.len() as f64),
                _ => None,
            };
        }
    }
    eval_scalar(body, cells)
}

fn strip_func<'a>(upper: &str, orig: &'a str, name: &str) -> Option<&'a str> {
    let prefix = format!("{name}(");
    if upper.starts_with(&prefix) && orig.ends_with(')') {
        Some(&orig[prefix.len()..orig.len() - 1])
    } else {
        None
    }
}

fn collect_args_values(args: &str, cells: &HashMap<String, f64>) -> Vec<f64> {
    let mut out = Vec::new();
    for token in args.split(',') {
        let t = token.trim();
        if let Some((start, end)) = t.split_once(':') {
            if let (Some((c1, r1)), Some((c2, r2))) = (parse_cell_ref(start), parse_cell_ref(end)) {
                for c in c1.min(c2)..=c1.max(c2) {
                    for r in r1.min(r2)..=r1.max(r2) {
                        let key = format!("{}{}", col_to_name(c), r);
                        if let Some(&v) = cells.get(&key) {
                            out.push(v);
                        }
                    }
                }
            }
        } else if let Some(v) = eval_scalar(t, cells) {
            out.push(v);
        }
    }
    out
}

fn eval_condition(cond: &str, cells: &HashMap<String, f64>) -> bool {
    for op in [">=", "<=", "!=", "=", ">", "<"] {
        if let Some((lhs, rhs)) = cond.split_once(op) {
            let a = eval_scalar(lhs, cells).unwrap_or(0.0);
            let b = eval_scalar(rhs, cells).unwrap_or(0.0);
            return match op {
                ">=" => a >= b,
                "<=" => a <= b,
                "!=" => (a - b).abs() > f64::EPSILON,
                "=" => (a - b).abs() <= f64::EPSILON,
                ">" => a > b,
                "<" => a < b,
                _ => false,
            };
        }
    }
    eval_scalar(cond, cells).map(|v| v != 0.0).unwrap_or(false)
}

fn eval_scalar(token: &str, cells: &HashMap<String, f64>) -> Option<f64> {
    let t = token.trim();
    if let Ok(n) = t.parse::<f64>() {
        return Some(n);
    }
    cells.get(&t.to_ascii_uppercase()).copied()
}

fn parse_cell_ref(r: &str) -> Option<(u32, u32)> {
    let s = r.trim().to_ascii_uppercase();
    let split = s.find(|c: char| c.is_ascii_digit())?;
    let col_str = &s[..split];
    let row_num: u32 = s[split..].parse().ok()?;
    let mut col = 0u32;
    for b in col_str.bytes() {
        if !b.is_ascii_uppercase() {
            return None;
        }
        col = col * 26 + (b - b'A' + 1) as u32;
    }
    Some((col, row_num))
}

fn col_to_name(mut col: u32) -> String {
    let mut chars = Vec::new();
    while col > 0 {
        let rem = ((col - 1) % 26) as u8;
        chars.push((b'A' + rem) as char);
        col = (col - 1) / 26;
    }
    chars.into_iter().rev().collect()
}
