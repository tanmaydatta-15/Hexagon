<div align="center">

<img src="public/assets/hexagon-banner.svg" alt="Hexagon — Unified Offline-First Android Media Suite" width="100%" />

<br />
<br />

<a href="https://github.com/tanmaydatta-15/Hexagon/releases/latest">
  <img src="public/assets/badge-github.svg" alt="Get it on GitHub" height="54" />
</a>
&nbsp;&nbsp;
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/tanmaydatta-15/Hexagon">
  <img src="public/assets/badge-obtainium.svg" alt="Track with Obtainium" height="54" />
</a>

<br />
<br />

![Android API 24+](https://img.shields.io/badge/Android-API%2024%2B-30D158?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
[![GitHub Release](https://img.shields.io/github/v/release/tanmaydatta-15/Hexagon?style=for-the-badge&color=2563EB&label=Release)](https://github.com/tanmaydatta-15/Hexagon/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/tanmaydatta-15/Hexagon/total?style=for-the-badge&color=7C3AED&label=Downloads)](https://github.com/tanmaydatta-15/Hexagon/releases)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-F59E0B?style=for-the-badge)](LICENSE)
![OTA Binary Delta](https://img.shields.io/badge/OTA-xdelta3%20Binary%20Delta-10B981?style=for-the-badge)

</div>

---

## Why Hexagon?

Modern Android media tools force you to juggle five separate apps—one for local lossless music, another for video playback, a third for `yt-dlp` downloads, a fourth for FFmpeg conversion, and a fifth for tag editing—usually behind cloud accounts and telemetry walls.

**Hexagon** unifies everything into a single, **100% offline-first, account-free** Jetpack Compose suite built by **Tanmay Datta**:
- **Zero Accounts, Zero Telemetry:** No Google/YouTube Music sign-in, no Spotify sync, no Discord RPC, no Last.fm/ListenBrainz scrobbling, no Listen Together rooms, and no WebDAV/SMB logins. Your media vault stays strictly on your device.
- **Bit-Accurate Native Media Engines:** Powered by **AndroidX Media3 / ExoPlayer**, **NextLib / dav1d** software AV1 fallback, **yt-dlp**, **NewPipeExtractor**, **FFmpegKit**, **Room**, and **DataStore**.
- **Tactile Liquid-Glass Interface:** Floating frosted-glass pill navigation, gesture-driven stacked mini-player, true edge-to-edge Now Playing artwork with live inline lyrics preview, floating glass overflow sheet, and crisp mechanical haptics across playback, navigation, and Equalizer controls.
- **Whisper-Thin Binary Delta OTA Updates:** Built-in `xdelta3` binary-delta self-updater downloads tiny binary diffs directly from GitHub Releases and verifies integrity before installing.

---

## Features

| Pillar | Capabilities |
| :--- | :--- |
| **Liquid Glass & Spring Motion Engine** | Modular `ui/glass` engine with 4 persisted Glass material modes (**Pure AMOLED Off**, **Frosted**, **Crystal** with inner rim light & luminance-adaptive ink, and **Clear**), 4 spring-physics motion presets (**Calm**, **Balanced**, **Bouncy**, **Jelly**), squishy press feedback, synchronized tactile haptics, and an interactive live preview playground under `Settings → Appearance → Liquid Glass & Motion`. |
| **Expandable Studio Quick Dock** | Morphing floating **`+`** pill on Home & Explore that rotates `45°` with spring physics and fans upward with cascading haptic ticks into your pinned studio tools (Download URL, Compress Video, Convert Photo, Extract Audio, Scan Local Media), plus a drag-to-reorder **`Customize Dock`** sheet. |
| **Animated Replay Story Deck** | 100% local private analytics: auto-advancing 5-slide story deck with hold-to-pause & edge-tap navigation, animated count-up total listening time, **24-hour radial & bar Peak Listening Clock** (*Early Bird*, *Daytime Groover*, *Evening Listener*, *Night Owl*), blurred full-bleed Top Song reveal with instant preview, Top Artist & Album share bars, and **1-tap PNG Share (`↑`)** via `FileProvider`. |
| **Hi-Fi Audio & Lyrics Player** | True edge-to-edge full-bleed cover art with smooth bottom fade & `96dp` top scrim, live 2-line inline lyrics preview, floating translucent glass `...` menu, expanded blurred lyrics with floating **Provider (`🌐`)** selector (`LRCLIB`, `Genius`, Embedded tags) & offline **`文A` Romanized transliteration** (Devanagari, Bengali, Arabic/Urdu, Japanese, Korean, Cyrillic, Greek), lyrics sync offset stepper, Sleep Timer, system Media Output Switcher, and 10-band Equalizer + 13×9 Dynamic Tone Matrix Pad with haptic detents. |
| **Smart Queue & Local Vault** | Gesture-enabled mini-player (swipe left/right to skip, swipe down to dismiss), drag-to-reorder queue, multi-select `Select` & delete, `Clear` upcoming queue, persisted **AutoPlay similar local music**, Room-backed custom playlists, MediaStore smart scanner (filters out `.js`/`.ts`/`.json`/scripts, `<100 KB` & `<2s` junk), and **Folder whitelist / blacklist filter**. |
| **Video Player** | Gesture controls (double-tap sides to seek, vertical swipe for volume & brightness), Picture-in-Picture (PiP), speed/repeat controls, and hardware + `dav1d` AV1 decoding. |
| **Hybrid Downloader** | **NewPipeExtractor + yt-dlp + FFmpegKit** local media downloader with configurable format/container/quality presets, Wi-Fi-only guard, metadata/artwork embedding, and subtitle muxing. |
| **Photo Studio & Video/Audio Forge** | Local batch conversion for **AVIF, JPEG XL, WebP** (with GPS/EXIF stripping), hardware-first Media3 `Transformer` for standard **H.264 / HEVC / M4A (AAC)** transcodes, and FFmpegKit for **AV1 / MKV / WebM / IAMF (AOMedia) / Opus / FLAC / MP3**. |
| **Audio Tag Editor & Diagnostics** | Grouped Material 3 Tag Editor (11 ID3/Vorbis/MP4 fields + embedded cover & LRC editor), **Codec Radar** hardware MediaCodec diagnostics, and **Granular Cache Controls** with live byte readouts for Artwork, Lyrics, and Temp files. |

---

## Screenshots

<div align="center">

| Home & Mood Vault | Full-Bleed Now Playing | Synced & Romanized Lyrics |
| :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="240" alt="Hexagon Home Screen" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="240" alt="Hexagon Now Playing" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" width="240" alt="Hexagon Synced Lyrics" /> |

</div>

<details>
<summary><strong>More Screenshots (Library, Studio, Replay & Settings)</strong></summary>
<br />
<div align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.jpg" width="260" alt="Hexagon Library & Settings" />
</div>
</details>

---

## Download & Which APK Should I Download?

Grab the latest signed APK from [**GitHub Releases**](https://github.com/tanmaydatta-15/Hexagon/releases/latest) or track automatic updates with [**Obtainium**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/tanmaydatta-15/Hexagon) (or Hexagon's built-in `xdelta3` OTA updater).

| APK Variant | Recommended For | Architecture | Notes |
| :--- | :--- | :--- | :--- |
| **`Hexagon-vX.Y.Z-arm64-v8a.apk`** | **Almost all modern Android phones (2018+)** | `arm64-v8a` | Smallest download & supports binary-delta OTA patches (`update-arm64.patch`). |
| **`Hexagon-vX.Y.Z-universal.apk`** | Older 32-bit devices, tablets, emulators, or unsure | `arm64-v8a` + `armeabi-v7a` + `x86_64` | Universal compatibility across every ABI. |

### APK Signing Certificate (SHA-256 Fingerprint)
Verify authenticity before sideloading (`apksigner verify --print-certs Hexagon-*.apk`):
```text
Package: com.tanmaydatta.hexagon
Source:  https://github.com/tanmaydatta-15/Hexagon/releases
Verify:  Compare against SHA256SUMS.txt attached to every GitHub Release
```

---

## Acknowledgments

Hexagon stands on the shoulders of extraordinary open-source projects:
- [**Artefact**](https://github.com/Chethan616/Artefact) — Liquid Glass surfaces, luminance-adaptive ink, spring-physics motion & haptic feedback vocabulary inspiration
- [**BitChord**](https://github.com/kushagrasinghx/BitChord) — GPL-3.0 liquid-glass player aesthetics, lyrics & Replay inspiration
- [**Seal**](https://github.com/JunkFood02/Seal) & [**YTDLnis**](https://github.com/deniscerri/ytdlnis) — Local downloader configuration & workflow inspiration
- [**OuterTune**](https://github.com/OuterTune/OuterTune) — Local audio library, scanner & player architecture inspiration
- [**NextPlayer**](https://github.com/anilbeesetti/nextplayer) & [**NextLib / dav1d**](https://github.com/anilbeesetti/nextlib) — Gesture video player ergonomics & software AV1 codec extensions
- [**AndroidX Media3 & ExoPlayer**](https://github.com/androidx/media) — Native audio/video playback & media sessions
- [**yt-dlp**](https://github.com/yt-dlp/yt-dlp) & [**youtubedl-android**](https://github.com/yausername/youtubedl-android) — Local URL media extraction
- [**NewPipeExtractor**](https://github.com/TeamNewPipe/NewPipeExtractor) — Fast metadata & stream resolution
- [**FFmpegKit**](https://github.com/arthenica/ffmpeg-kit) — Local transcoding, muxing & audio/video forge
- [**LRCLIB**](https://lrclib.net) & [**Coil**](https://github.com/coil-kt/coil) — Synced lyrics & smooth artwork loading

---

## License & Copyright

**Hexagon** is free and open-source software licensed under the [**GNU General Public License v3.0 (GPL-3.0)**](LICENSE).

> Copyright © 2025–2026 **Tanmay Datta** (`@tanmaydatta-15`).  
> See [CONTRIBUTING.md](CONTRIBUTING.md), [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md), and [SECURITY.md](SECURITY.md) for community and security guidelines.

---

## Star History

<div align="center">
  <a href="https://star-history.com/#tanmaydatta-15/Hexagon&Date">
    <img src="https://api.star-history.com/svg?repos=tanmaydatta-15/Hexagon&type=Date" alt="Star History Chart for tanmaydatta-15/Hexagon" width="720" />
  </a>
</div>
