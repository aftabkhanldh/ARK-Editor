<p align="center">
  <img src="icon.png" alt="ARK Editor" width="128" />
</p>

<h1 align="center">ARK Editor</h1>

<p align="center">
  <strong>Mobile Video Editor by Ruak Studio</strong><br />
  Developed by Aftab Khan &bull; Version 1.0.0 &bull; Android (API 26–37) &bull; MIT License
</p>

ARK Editor is a free, open-source, privacy-first multi-track video editor for Android phones and tablets, built with Kotlin, Jetpack Compose, Media3, Hilt, Room, OpenGL ES 3.0, and FFmpegKitNext. No accounts, no ads, no analytics — projects stay on your device.

## Key Features

- **Timeline & Editing**: Multi-track video, audio, overlay, text, and adjustment tracks; trim, split, slip, slide, roll, duplicate, reverse, freeze frame, speed ramps, keyframes, undo/redo, autosave, and version snapshots.
- **Liquid Glass UI & Theme Lab**: Translucent layered glass design system with 3 live themes — **Aurora Glass**, **Golden Hour**, and **Neon Reel**.
- **Effects, Transitions & Color**: GPU video effects and transitions, blend modes, chroma key, masks, color wheels, RGB curves, HSL qualifier, LUT import (`.cube`/`.3dl`), scopes (histogram, waveform, vectorscope), and unified Adjust controls.
- **Audio**: Multi-track mixer, EQ/DSP effects, voiceover recording, beat detection, loudness normalization (EBU R128), and DeepFilterNet 3 noise reduction.
- **Text, Captions & Stickers**: Animated text styles, captions, subtitle export (SRT/VTT/ASS), and on-device Whisper auto-captions (explicit model download).
- **Offline Templates & AI Prompt Hub**: Built-in editable JSON video templates and an offline 100-prompt AI video prompt library.
- **Export**: H.264, HEVC, AV1, and VP9 (hardware capability gated), 480p to 4K, platform presets, GIF, frame grab, audio/stem export, and post-export verification.
- **Languages**: English, Spanish, Simplified Chinese, and Hindi (starter core strings).

## Build from Source

### Requirements
- JDK 21
- Android SDK 37 (build-tools 36.0.0 / 37.0.0)
- Gradle 9.9.4 (via wrapper) / AGP 9.4.1

```bash
# Debug APKs (ABI splits + universal)
./gradlew assembleDebug

# Unit tests
./gradlew :app:testQaUnitTest

# Release APKs (configure keystore.properties locally; never commit keys)
./gradlew assembleRelease
```

### Package identity
- **App name**: ARK Editor
- **Studio**: Ruak Studio
- **Developer**: Aftab Khan
- **Application ID / Namespace**: `com.ruakstudio.arkeditor`
- **Version**: `1.0.0` (`versionCode = 1`)

### Signing
Create a gitignored `keystore.properties` at the repository root (or export `CLEARCUT_STORE_FILE`, `CLEARCUT_STORE_PASSWORD`, `CLEARCUT_KEY_ALIAS`, `CLEARCUT_KEY_PASSWORD`) before running `./gradlew assembleRelease`. Never commit keystore files or passwords.

## Credits
Based on [ClearCut](https://github.com/SysAdminDoc/ClearCut) by SysAdminDoc (MIT License).
Third-party native and library notices are preserved in [NOTICE](NOTICE) and available inside the app under **Settings > About > Third-party notices**.

## License
MIT — see [LICENSE](LICENSE).
