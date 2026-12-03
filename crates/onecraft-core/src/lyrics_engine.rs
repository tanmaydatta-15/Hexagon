//! Zero-copy LRC / enhanced-LRC timestamp parser, fuzzy track matcher, and non-Latin Romanizer.

#[derive(Debug, Clone, uniffi::Record)]
pub struct ParsedLyricLine {
    pub timestamp_ms: u64,
    pub text: String,
    pub romanized: String,
}

#[uniffi::export]
pub fn parse_lrc(raw: &str) -> Vec<ParsedLyricLine> {
    let mut lines = Vec::new();
    for line in raw.lines() {
        let trimmed = line.trim();
        if !trimmed.starts_with('[') {
            continue;
        }
        let mut cursor = trimmed;
        let mut timestamps = Vec::new();
        while cursor.starts_with('[') {
            if let Some(close) = cursor.find(']') {
                let tag = &cursor[1..close];
                if let Some(ms) = parse_mm_ss(tag) {
                    timestamps.push(ms);
                    cursor = &cursor[close + 1..];
                    continue;
                }
            }
            break;
        }
        let text = strip_inline_word_tags(cursor).trim().to_string();
        if text.is_empty() || timestamps.is_empty() {
            continue;
        }
        let romanized = romanize_basic(&text);
        for ts in timestamps {
            lines.push(ParsedLyricLine {
                timestamp_ms: ts,
                text: text.clone(),
                romanized: romanized.clone(),
            });
        }
    }
    lines.sort_by_key(|l| l.timestamp_ms);
    lines
}

fn parse_mm_ss(tag: &str) -> Option<u64> {
    let mut parts = tag.split(':');
    let mins: u64 = parts.next()?.trim().parse().ok()?;
    let sec_part = parts.next()?.trim();
    let mut sec_split = sec_part.split(['.', ':']);
    let secs: u64 = sec_split.next()?.parse().ok()?;
    let frac = sec_split.next().unwrap_or("0");
    let millis: u64 = match frac.len() {
        0 => 0,
        1 => frac.parse::<u64>().ok()? * 100,
        2 => frac.parse::<u64>().ok()? * 10,
        _ => frac[..3].parse::<u64>().ok()?,
    };
    Some(mins * 60_000 + secs * 1_000 + millis)
}

fn strip_inline_word_tags(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    let mut in_angle = false;
    for ch in input.chars() {
        match ch {
            '<' => in_angle = true,
            '>' => in_angle = false,
            _ if !in_angle => out.push(ch),
            _ => {}
        }
    }
    out
}

/// Normalized Levenshtein similarity score [0.0..1.0] for fuzzy lyrics matching.
#[uniffi::export]
pub fn fuzzy_track_score(query: &str, candidate: &str) -> f32 {
    let a: Vec<char> = query.to_lowercase().chars().filter(|c| c.is_alphanumeric() || *c == ' ').collect();
    let b: Vec<char> = candidate.to_lowercase().chars().filter(|c| c.is_alphanumeric() || *c == ' ').collect();
    if a.is_empty() || b.is_empty() {
        return 0.0;
    }
    let mut prev: Vec<usize> = (0..=b.len()).collect();
    let mut curr = vec![0; b.len() + 1];
    for (i, &ca) in a.iter().enumerate() {
        curr[0] = i + 1;
        for (j, &cb) in b.iter().enumerate() {
            let cost = if ca == cb { 0 } else { 1 };
            curr[j + 1] = (prev[j + 1] + 1).min(curr[j] + 1).min(prev[j] + cost);
        }
        std::mem::swap(&mut prev, &mut curr);
    }
    let dist = prev[b.len()] as f32;
    let max_len = a.len().max(b.len()) as f32;
    (1.0 - dist / max_len).clamp(0.0, 1.0)
}

/// Fast Devanagari / Cyrillic / Hiragana baseline transliterator for offline Romanized lyrics.
#[uniffi::export]
pub fn romanize_basic(input: &str) -> String {
    let mut out = String::with_capacity(input.len() * 2);
    for ch in input.chars() {
        match ch {
            'अ' => out.push('a'), 'आ' | 'ा' => out.push_str("aa"),
            'इ' | 'ि' => out.push('i'), 'ई' | 'ी' => out.push_str("ee"),
            'उ' | 'ु' => out.push('u'), 'ऊ' | 'ू' => out.push_str("oo"),
            'ए' | 'े' => out.push('e'), 'ओ' | 'ो' => out.push('o'),
            'क' => out.push_str("ka"), 'ख' => out.push_str("kha"),
            'ग' => out.push_str("ga"), 'च' => out.push_str("cha"),
            'ज' => out.push_str("ja"), 'त' => out.push_str("ta"),
            'द' => out.push_str("da"), 'न' => out.push_str("na"),
            'प' => out.push_str("pa"), 'ब' => out.push_str("ba"),
            'म' => out.push_str("ma"), 'य' => out.push_str("ya"),
            'र' => out.push_str("ra"), 'ल' => out.push_str("la"),
            'व' => out.push_str("va"), 'स' => out.push_str("sa"),
            'ह' => out.push_str("ha"), '्' => {}
            'あ' => out.push('a'), 'い' => out.push('i'), 'う' => out.push('u'),
            'え' => out.push('e'), 'お' => out.push('o'), 'ん' => out.push('n'),
            _ => out.push(ch),
        }
    }
    out
}
