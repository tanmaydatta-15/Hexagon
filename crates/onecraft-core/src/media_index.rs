//! Parallel local media/document scanner, MIME & magic-byte validator, and stub filter.

use rayon::prelude::*;
use std::fs::File;
use std::io::Read;
use std::path::Path;

const MIN_MEDIA_SIZE_BYTES: u64 = 100 * 1024; // 100 KB
const MIN_MEDIA_DURATION_MS: u64 = 2_000; // 2 seconds

const REJECTED_EXTENSIONS: &[&str] = &[
    "js", "mjs", "cjs", "ts", "tsx", "json", "html", "htm", "css", "xml", "map", "log", "tmp",
    "part", "bak", "ini", "cfg", "sh", "bat", "py", "kt", "java", "rs",
];

#[derive(Debug, Clone, uniffi::Record)]
pub struct ScannedMediaEntry {
    pub path: String,
    pub mime_guess: String,
    pub size_bytes: u64,
    pub is_valid: bool,
}

/// Validates file extension, magic bytes, minimum file size (100 KB), and duration (2 s).
#[uniffi::export]
pub fn validate_media_candidate(
    file_name: &str,
    header_bytes: &[u8],
    size_bytes: u64,
    duration_ms: u64,
) -> bool {
    let ext = Path::new(file_name)
        .extension()
        .and_then(|e| e.to_str())
        .map(|s| s.to_ascii_lowercase())
        .unwrap_or_default();

    if REJECTED_EXTENSIONS.contains(&ext.as_str()) {
        return false;
    }
    if size_bytes < MIN_MEDIA_SIZE_BYTES {
        return false;
    }
    if duration_ms > 0 && duration_ms < MIN_MEDIA_DURATION_MS {
        return false;
    }
    detect_magic_mime(header_bytes).is_some()
}

/// Inspects leading magic bytes to identify genuine audio/video/image/document containers.
#[uniffi::export]
pub fn detect_magic_mime(bytes: &[u8]) -> Option<String> {
    if bytes.len() < 4 {
        return None;
    }
    // Reject obvious UTF-8 text / JSON / HTML / JS stubs
    let trimmed = bytes.iter().copied().skip_while(|b| b.is_ascii_whitespace()).take(16).collect::<Vec<u8>>();
    if trimmed.starts_with(b"<!DOCTYPE") || trimmed.starts_with(b"<html") || trimmed.starts_with(b"{\"") {
        return None;
    }
    if bytes.starts_with(b"ID3") || (bytes[0] == 0xFF && (bytes[1] & 0xE0) == 0xE0) {
        return Some("audio/mpeg".to_string());
    }
    if bytes.starts_with(b"fLaC") {
        return Some("audio/flac".to_string());
    }
    if bytes.starts_with(b"OggS") {
        return Some("audio/ogg".to_string());
    }
    if bytes.starts_with(b"RIFF") && bytes.len() >= 12 {
        return match &bytes[8..12] {
            b"WAVE" => Some("audio/wav".to_string()),
            b"WEBP" => Some("image/webp".to_string()),
            b"AVI " => Some("video/x-msvideo".to_string()),
            _ => None,
        };
    }
    if bytes.len() >= 12 && &bytes[4..8] == b"ftyp" {
        let brand = &bytes[8..12];
        return match brand {
            b"M4A " | b"M4B " => Some("audio/mp4".to_string()),
            b"avif" | b"avis" => Some("image/avif".to_string()),
            _ => Some("video/mp4".to_string()),
        };
    }
    if bytes.starts_with(&[0x1A, 0x45, 0xDF, 0xA3]) {
        return Some("video/x-matroska".to_string());
    }
    if bytes.starts_with(b"%PDF-") {
        return Some("application/pdf".to_string());
    }
    if bytes.starts_with(&[0x89, b'P', b'N', b'G']) {
        return Some("image/png".to_string());
    }
    if bytes.starts_with(&[0xFF, 0xD8, 0xFF]) {
        return Some("image/jpeg".to_string());
    }
    if bytes.starts_with(&[0xFF, 0x0A]) || (bytes.len() >= 12 && &bytes[0..12] == b"\x00\x00\x00\x0CJXL \x0D\x0A\x87\x0A") {
        return Some("image/jxl".to_string());
    }
    None
}

/// Parallel directory scanner leveraging Rayon worker pool.
#[uniffi::export]
pub fn scan_paths_parallel(paths: Vec<String>) -> Vec<ScannedMediaEntry> {
    paths
        .into_par_iter()
        .map(|path| {
            let meta_size = std::fs::metadata(&path).map(|m| m.len()).unwrap_or(0);
            let mut buf = [0u8; 32];
            let read_len = File::open(&path)
                .and_then(|mut f| f.read(&mut buf))
                .unwrap_or(0);
            let mime = detect_magic_mime(&buf[..read_len]).unwrap_or_default();
            let valid = validate_media_candidate(&path, &buf[..read_len], meta_size, 0);
            ScannedMediaEntry {
                path,
                mime_guess: mime,
                size_bytes: meta_size,
                is_valid: valid,
            }
        })
        .collect()
}
