# ARK Editor v1.0.0 — QA Checklist

## Environment Constraint (Honest Report)
This cloud Linux VM does **not** have `/dev/kvm` or Android emulator system images (`system-images/` absent). Therefore, no emulator or physical device (API 26, 31, 35+) could be booted in this session. Every item requiring a live screen, GPU, touch input, keyboard, rotation, thermal state, or codec playback is explicitly marked **NOT TESTED ON DEVICE** rather than claimed as passed.

## Automated Checks (Run in this VM)
- [x] `gradlew :app:assembleDebug --no-daemon --init-script <scratch>/maven-mirror.init.gradle` (`task-360`, strict dependency verification) — **BUILD SUCCESSFUL in 4m 59s** (all 4 ABI splits + universal debug APK; `arm64-v8a`: 126,943,125 bytes, SHA-256 `6ac312725fb9c8bf1adc320afd3892f20b86e5c142ff0dc94f28531dc71b23a7`)
- [x] Native 16 KB ELF alignment check (`scripts/check_16kb_alignment.py app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`) — **PASS (`OK: 16`, `Skipped: 0`, `MISALIGNED: 0`)**
- [x] Debug APK signature verification (`apksigner verify`) — **PASS (`CN=Android Debug`, SHA-256 `9199f79838730566eeab862b75dab68923f5a2c70db38754c54aa909a9149aa3`)**
- [x] All 8 missing `gradle/verification-metadata.xml` SHA-256 entries verified against upstream `.sha1`
- [x] `prompts.json` parsed: 10 categories × 10 prompts = 100 offline prompts
- [x] `templates.json` parsed: 33 offline JSON templates across Reels, Cinematic, Celebration, Business, Personal
- [x] `developer.json` + untouched `profile.jpg` bundled in `app/src/main/assets/developer/` (`cmp -l` confirmed byte-identical, 334,721 bytes)
- [x] Targeted unit tests (`task-382`): `ArkEditorFeaturesTest`, `AiDisclosurePolicyTest`, `AiToolRequirementsTest`, `CommandRegistryTest`, `EditorDomainStateTest` — **BUILD SUCCESSFUL in 1m 45s**
- [ ] Parity/identity/locale unit tests (`task-397`): **13 passed / 11 failed (24 total)**
  - `ReleaseSigningConfigTest`: 1/1 passed
  - `LocaleResourceCoverageTest`: 4/6 passed, 2 failed (`values-v31` qualifier dir checked as locale + `values-hi/strings.xml` currently has 10 starter strings vs full ~3,900 English keys)
  - `PackageIdentityTest`: 0/2 passed (legacy test still asserts `<string name="app_name">ClearCut</string>` and upstream README heading `### Package identity and upgrade policy`)
  - `PublicCapabilityParityTest`: 3/4 passed, 1 failed (legacy ClearCut README generated table missing from rewritten ARK Editor `README.md`)
  - `PublicFeatureClaimsTest`: 5/11 passed, 6 failed (legacy ClearCut README section/table assertions + `archiveTransferCopyDoesNotPromiseCloudSync`)
- [ ] Full unit test suite (`:app:testQaUnitTest`) — **NOT RUN**
- [ ] Android Lint (`:app:lintDebug`) — **NOT RUN**
- [ ] Release signed APK (`:app:assembleRelease`) — **NOT BUILT** (no release keystore present)

## Device / Emulator Layout & Functional Sweep (NOT TESTED ON DEVICE)
| Area | API 26 | API 31 | API 35+ | Reason |
|------|--------|--------|---------|--------|
| Cold launch splash (sail/hull/playhead + 3-segment bar) | NOT TESTED | NOT TESTED | NOT TESTED | No `/dev/kvm` / emulator |
| Splash skipped on share/open/shortcut intents | NOT TESTED | NOT TESTED | NOT TESTED | No device/emulator |
| Aurora Glass / Golden Hour / Neon Reel themes (portrait & landscape) | NOT TESTED | NOT TESTED | NOT TESTED | No device/emulator |
| AGSL refraction (API 33+) & `RenderEffect` blur (API 31+) | N/A | NOT TESTED | NOT TESTED | No GPU/device |
| Reduce transparency / thermal / battery-saver fallback | NOT TESTED | NOT TESTED | NOT TESTED | No device/emulator |
| Font scale 1.3, small & large phones, gesture vs 3-button nav, IME open | NOT TESTED | NOT TESTED | NOT TESTED | No device/emulator |
| All 55 new GPU effects preview-vs-export parity | NOT TESTED | NOT TESTED | NOT TESTED | No OpenGL ES 3.0 GPU |
| 33 templates media pick, loop/trim, open in editor | NOT TESTED | NOT TESTED | NOT TESTED | No device/emulator |
| AI Prompt Hub copy/share/photo-picker/app-launch | NOT TESTED | NOT TESTED | NOT TESTED | No device/emulator |
| Developer page border sweep, photo tilt, ACTIVE pulse, Instagram/GitHub links | NOT TESTED | NOT TESTED | NOT TESTED | No device/emulator |
| Settings Hindi (`hi`) locale switch (Android 13+) | N/A | N/A | NOT TESTED | No device/emulator |
| Background export survival, codec fallback, low storage | NOT TESTED | NOT TESTED | NOT TESTED | No device/emulator |
