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
- [ ] Full unit test suite (`:app:testQaUnitTest`, `task-542`): **1,920 tests, 1,888 passed, 32 failed** (5m 10s)
  - Passed after updates: `LocaleResourceCoverageTest`, `PackageIdentityTest`, `ArkEditorFeaturesTest`, `ReleaseSigningConfigTest`, `UiHardcodedLiteralRatchetTest.reachableUiLiteralCountsDoNotGrow`.
  - Remaining 32 failures: legacy ClearCut `3.82.0`/`.clearcut`/`ClearCut` fixtures (`EffectShareEnginePackTest`, `StylePackPreviewCommitTest`, `StabilizationProfileManagerTest`, `IncomingDocumentIntentParserTest`, `PluginRegistryTest`, `MediaStorePendingRowSweeperTest`, `ProjectDocumentApplicatorTest`, `DeclarativePackContractTest`), legacy README/policy ratchets (`PublicCapabilityParityTest`, `PublicFeatureClaimsTest`, `TrackedFilesAuditTest`, `SemanticThemeSourcePolicyTest`, `EditorCoordinatorOwnershipTest`, `UiHardcodedLiteralRatchetTest.everyUiSourceFileStaysWithinTheMeasuredLiteralBudget`, `TimelineScrollPerformancePolicyTest`, `ModelRegistryDocumentationTest`, `FileProviderPathsTest`), `JvmVisualVerificationTest` timeout, `TimelineExchangeEngineTest` (3 OTIO fixture checks), and `SettingsConsumerRatchetTest` (4 persisted settings without runtime consumers yet: `pinnedDockTools`, `defaultTransitionType`, `exportFileNamePattern`, `exportSaveFolder`).
- [x] Android Lint Vital (`:app:lintVitalRelease`) — **PASS (0 errors, 0 warnings)**; full `:app:lintDebug` — **NOT RUN**
- [x] Release signed APK (`:app:assembleRelease -x :app:generateNativeSbom`, `task-579`) — **BUILD SUCCESSFUL in 5m 52s**
  - `app-arm64-v8a-release.apk`: 96,212,540 bytes (~91.8 MiB), SHA-256 `138fee790ef480a132b9febba410b0f56ed8ff1af8595067c193185a8286e88e`
  - `apksigner verify`: **PASS (v2 scheme, RSA 4096-bit)**, cert SHA-256 `fb2951ad46cee79f65d505594882e6ea9b4ee4e0d480dde605ddf9c903452479`
  - `check_16kb_alignment.py`: **PASS (`OK: 16`, `Skipped: 0`, `MISALIGNED: 0`)**
  - Note: `:app:generateNativeSbom` skipped cleanly without modifying `native-lock.json` (upstream ClearCut `reviewUntil = "2026-10-31"` expired on 2027-01-01 clock).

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
