# ARK Editor v1.0.0 — Build Progress

Branch: `ark-editor-v1` (base commit: `997fdaa`, upstream ClearCut v3.82.0)
Package / Namespace: `com.ruakstudio.arkeditor`
Studio / Developer: Ruak Studio / Aftab Khan
Environment note: Cloud Linux VM has no `/dev/kvm` or Android emulator system images; hardware emulator/device verification (API 26/31/35+) is not possible here and will be reported honestly.

## Last Build Result
- Commit `2ddafe5`: `./gradlew assembleDebug --no-daemon` — BUILD SUCCESSFUL (19s, strict verification enabled via Maven Central mirror init script; 16 KB alignment OK 16/16; debug signature valid).

## Phase Checklist

### Phase 0: Setup & Audit
- [x] Read master prompt (`ARK_Editor_Final_Prompt_v2.md`)
- [x] Extract and inspect `brand/` assets (`ARK_Editor_LiquidGlass_Brand`)
- [x] Create `ark-editor-v1` branch and preserve local build fixes (`gradlew +x`, `gradle/verification-metadata.xml`)
- [x] Copy brand kit to repo root `brand/`
- [ ] Complete detailed audit of `UpdateChecker`, planned AI stubs, `ShaderEffect`, `TemplateManager`, `Mocha` tokens

### Phase 1: Rebrand and Cleanup
- [ ] Update `applicationId` / `namespace` to `com.ruakstudio.arkeditor`, version `1.0.0` (`versionCode = 1`)
- [ ] Rename Kotlin/Java package `com.novacut.editor` -> `com.ruakstudio.arkeditor` and Room schema dir
- [ ] Rebrand app name ("ARK Editor"), strings (`en`, `es`, `zh-rCN`, plus `hi` in Phase 9), themes, shortcuts, intent actions, export paths/names, metadata, user agent
- [ ] Replace launcher icons from `brand/android/` (all densities + adaptive XML, remove duplicate `ic_launcher_colors.xml`)
- [ ] Remove `UpdateChecker` / `UpdateCheckPolicy` / `ReleaseAssetPicker` and settings entry
- [ ] Remove `verifyReleaseSigningIdentity` and `release-signing-identity.json` (read keystore from `keystore.properties`)
- [ ] Remove unused planned AI stub engines and UI references (`FrameInterpolationEngine`, `UpscaleEngine`, `VideoMattingEngine`, `StyleTransferEngine`, tap-to-segment stubs)
- [ ] Remove upstream `artifacts/` screenshots and unused upstream branding assets
- [ ] Update `LICENSE` (keep upstream MIT + add Aftab Khan / Ruak Studio), root `icon.png`, `CHANGELOG.md` (1.0.0), `README.md` (with Credits), `scripts/package_identity.json`
- [ ] Build + unit tests + commit

### Phase 2: Splash
- [ ] Android SplashScreen API first frame
- [ ] Compose animated splash matching `brand/splash/splash_preview_1080x2400.png` (real Compose text/progress over `splash_background.png` and `mark_transparent.png`)
- [ ] Skip splash for share/open intents; tie to real startup (~max 1.5s)
- [ ] Build + unit tests + commit

### Phase 3: Liquid Glass UI
- [ ] Bundle Poppins + Inter fonts (with OFL license files)
- [ ] Design tokens + `GlassSurface`, `GlassButton`, `GlassSheet`, `GlassTabBar`, `GlassSlider` + AGSL refraction (API 33+), `RenderEffect` blur (API 31+), translucent fallback (<31), thermal/low-memory/reduce-transparency gates
- [ ] New home screen (Projects, Templates, Prompt Hub, Theme Lab, Settings) + new editor layout (floating bottom dock, contextual clip toolbar, compact top bar)
- [ ] Shared icon set + 48dp touch targets + phone/tablet/landscape support
- [ ] Remove direct `Mocha.*` hardcoded screen usage
- [ ] Build + unit tests + commit

### Phase 4: Theme Lab (3 Live Themes)
- [ ] Aurora Glass (default), Golden Hour, Neon Reel
- [ ] Live animated preview cards + instant full-app switch + DataStore persistence
- [ ] Theme-distinct shapes, accents, icon style, motion; pause background animation during playback/export/battery saver
- [ ] Build + unit tests + commit

### Phase 5: Editing Tools
- [ ] Audit & verify existing tools + fix bugs
- [ ] Real frame Crop tool (drag handles, ratio presets, straighten, keyframes)
- [ ] Audio additions (add music, extract audio, waveform trim, fades, beat markers/snap, synthesized/CC0 SFX pack with source note)
- [ ] Original built-in sticker pack with categories
- [ ] Unified Adjust panel (14 controls + before/after hold + apply to all + 30+ filter presets)
- [ ] Build + unit tests + commit

### Phase 5B: No Missing Tools
- [ ] Write `docs/tool-matrix.md`
- [ ] Replace clip, canvas background (color/gradient/blurred video/image), clip animations (In/Out/Combo), voice effects, extract/detach audio, split-screen/collage, cover picker, preview color picker, on-device retouch, frame-blending smooth slow motion, custom font import, text styles/presets
- [ ] Build + unit tests + commit

### Phase 6: 55 New Trending GPU Effects
- [ ] Add all 55 effects across 7 categories (Glitch, Retro, Light, Motion, Lens, Art, Atmosphere) with intensity, preview thumbnail, category, search, favorites
- [ ] Match preview and export shaders; flash-safety check/warning on strobing effects
- [ ] Build + unit tests + commit

### Phase 7: 33 Offline JSON Templates
- [ ] Create 33 JSON templates across Reels, Cinematic, Celebration, Business, Personal
- [ ] Preview -> Use template -> pick media -> loop/trim fill -> editable timeline flow; keep user-saved templates
- [ ] Build + unit tests + commit

### Phase 8: AI Prompt Hub
- [ ] Copy `brand/prompts.json` to assets (10 categories x 10 prompts, offline)
- [ ] Category chips, search, favorites, detail view, Copy/Share, open Claude/ChatGPT/Gemini
- [ ] Reference image display/save/share or user photo picker + optional `sampleVideo` field
- [ ] Build + unit tests + commit

### Phase 9: Settings, About, Developer & Motion
- [ ] Grouped searchable Settings with all requested controls wired to real behavior (incl. Hindi `values-hi`)
- [ ] About page (`logo_for_dark_bg.png`, story, version/ABI, Ruak Studio/Aftab Khan, ClearCut MIT credit + license text)
- [ ] Developer page (`developer.json` + untouched `profile.jpg`, liquid glass hero card with animated border sweep, aurora bg, parallax, staggered spring entrance, ACTIVE pulse, Instagram button)
- [ ] Shared motion system (100–300ms, respects system remove-animations & in-app animation level)
- [ ] Build + unit tests + commit

### Phase 10: Export & Rendering
- [ ] Simple export sheet: Quick presets (WhatsApp Status, Reels, Shorts, TikTok, YouTube) + Advanced
- [ ] Estimated size/time, gallery save, share, encoder capability disable + fallback, storage pre-check, output verification
- [ ] Build + unit tests + commit

### Phase 11: QA Sweep, Tests & Delivery
- [ ] Layout/bug sweep documented honestly in `docs/qa-checklist.md`
- [ ] Update/run unit tests, Robolectric/UI checks, lint
- [ ] Build ABI-split debug APKs (and note release keystore status)
- [ ] Rebrand GitHub README/CHANGELOG/icon.png/description/topics
- [ ] Merge `ark-editor-v1` into `master` (default branch) and push (no force push)
- [ ] Final report in Hindi (Devanagari)
