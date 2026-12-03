//! yt-dlp JSON stream manifest parser, smart AV01/VP9/OPUS/M4A pairing ranker,
//! filename sanitizer, and xdelta3 SHA-256 patch verifier.

use serde::Deserialize;
use sha2::{Digest, Sha256};

#[derive(Debug, Clone, uniffi::Record)]
pub struct RankedFormatPair {
    pub video_format_id: String,
    pub audio_format_id: String,
    pub summary_label: String,
    pub container_hint: String,
    pub estimated_bytes: u64,
}

#[derive(Debug, Deserialize)]
struct YtDlpFormat {
    format_id: String,
    #[serde(default)]
    vcodec: Option<String>,
    #[serde(default)]
    acodec: Option<String>,
    #[serde(default)]
    height: Option<u32>,
    #[serde(default)]
    abr: Option<f64>,
    #[serde(default)]
    tbr: Option<f64>,
    #[serde(default)]
    filesize: Option<u64>,
    #[serde(default)]
    filesize_approx: Option<u64>,
}

#[derive(Debug, Deserialize)]
struct YtDlpManifest {
    #[serde(default)]
    formats: Vec<YtDlpFormat>,
}

/// Parses a `yt-dlp --dump-single-json` manifest and selects the optimal Video+Audio merge pair.
#[uniffi::export]
pub fn suggest_best_format_pair(manifest_json: &str) -> Option<RankedFormatPair> {
    let manifest: YtDlpManifest = serde_json::from_str(manifest_json).ok()?;
    let best_video = manifest
        .formats
        .iter()
        .filter(|f| f.vcodec.as_deref().unwrap_or("none") != "none" && f.acodec.as_deref().unwrap_or("none") == "none")
        .max_by(|a, b| video_rank(a).partial_cmp(&video_rank(b)).unwrap_or(std::cmp::Ordering::Equal))?;

    let best_audio = manifest
        .formats
        .iter()
        .filter(|f| f.acodec.as_deref().unwrap_or("none") != "none" && f.vcodec.as_deref().unwrap_or("none") == "none")
        .max_by(|a, b| audio_rank(a).partial_cmp(&audio_rank(b)).unwrap_or(std::cmp::Ordering::Equal))?;

    let vcodec = best_video.vcodec.as_deref().unwrap_or("vp9").to_ascii_uppercase();
    let acodec = best_audio.acodec.as_deref().unwrap_or("opus").to_ascii_uppercase();
    let container = if vcodec.contains("VP9") && acodec.contains("OPUS") {
        "WEBM"
    } else {
        "MP4"
    };
    let est = best_video.filesize.or(best_video.filesize_approx).unwrap_or(0)
        + best_audio.filesize.or(best_audio.filesize_approx).unwrap_or(0);

    Some(RankedFormatPair {
        video_format_id: best_video.format_id.clone(),
        audio_format_id: best_audio.format_id.clone(),
        summary_label: format!("{} ({}p) + {}", best_video.format_id, best_video.height.unwrap_or(0), best_audio.format_id),
        container_hint: container.to_string(),
        estimated_bytes: est,
    })
}

fn video_rank(f: &YtDlpFormat) -> f64 {
    let h = f.height.unwrap_or(0) as f64;
    let vc = f.vcodec.as_deref().unwrap_or("").to_ascii_lowercase();
    let codec_bonus = if vc.starts_with("av01") {
        35.0
    } else if vc.starts_with("vp9") || vc.starts_with("vp09") {
        25.0
    } else {
        10.0
    };
    h * 10.0 + codec_bonus + f.tbr.unwrap_or(0.0) * 0.01
}

fn audio_rank(f: &YtDlpFormat) -> f64 {
    let ac = f.acodec.as_deref().unwrap_or("").to_ascii_lowercase();
    let codec_bonus = if ac.contains("opus") {
        40.0
    } else if ac.contains("mp4a") || ac.contains("aac") {
        25.0
    } else {
        10.0
    };
    f.abr.or(f.tbr).unwrap_or(0.0) + codec_bonus
}

#[uniffi::export]
pub fn sanitize_filename(raw: &str) -> String {
    let cleaned: String = raw
        .chars()
        .map(|c| match c {
            '/' | '\\' | ':' | '*' | '?' | '"' | '<' | '>' | '|' | '\n' | '\r' | '\t' => '_',
            _ => c,
        })
        .collect();
    let trimmed = cleaned.trim().trim_matches('.');
    if trimmed.is_empty() {
        "OneCraft_Export".to_string()
    } else {
        trimmed.chars().take(120).collect()
    }
}

/// Computes lowercase hex SHA-256 digest and verifies xdelta3 patched APK integrity.
#[uniffi::export]
pub fn verify_sha256_bytes(data: &[u8], expected_hex: &str) -> bool {
    let mut hasher = Sha256::new();
    hasher.update(data);
    let actual = format!("{:x}", hasher.finalize());
    actual.eq_ignore_ascii_case(expected_hex.trim())
}
