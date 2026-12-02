# Contributing to Hexagon

Thank you for your interest in contributing to **Hexagon**, created and maintained by **Tanmay Datta** (`@tanmaydatta-15`)!

## Ways to Contribute

- **Bug Reports:** Open an issue in [tanmaydatta-15/Hexagon](https://github.com/tanmaydatta-15/Hexagon/issues) with your Android version, device model, and steps to reproduce.
- **Feature Suggestions:** Propose improvements to offline audio/video playback, synced lyrics, Media Studio conversion presets, downloader workflows, or Material 3 UI polish.
- **Pull Requests:**
  1. Fork the repository and create a descriptive branch (`feat/...` or `fix/...`).
  2. Follow Material 3 & Jetpack Compose conventions and keep Hexagon 100% offline/local-first and account-free.
  3. Decode the debug keystore before building locally:
     ```bash
     base64 -d debug.keystore.base64 > debug.keystore
     gradle assembleDebug
     ```
  4. Verify compilation passes cleanly before opening a PR.

## Release Workflow

Updating `versionCode` and `versionName` in `app/build.gradle.kts` and pushing to `main` triggers [`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml) to build per-ABI APKs, compute `xdelta3` binary delta patches, and publish a GitHub release automatically.
