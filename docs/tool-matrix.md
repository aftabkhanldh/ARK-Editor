# ARK Editor v1.0.0 — Tool Matrix (vs CapCut-level Mobile Editors)

Status key:
- **Exists & verified (build/code)**: present in codebase and compiled in this build; runtime device verification noted honestly in `docs/qa-checklist.md`.
- **Added**: newly added in ARK Editor v1.0.0.
- **Not possible**: not available on this build/environment with reason.

| Tool | Status | Location / Notes |
|------|--------|------------------|
| Import video / image / audio | Exists | Photo Picker + `ACTION_OPEN_DOCUMENT` (`MediaPickerSheet`) |
| Merge, cut, trim, split, reorder, duplicate, delete | Exists | `TimelineEditing.kt`, `EditorViewModel.kt`, multi-track timeline |
| Freeze frame & reverse | Exists | `VideoEngine.kt`, `FFmpegEngine.kt` (reversed clips >5m warn) |
| Speed & speed ramps | Exists | 0.1x–100x with curves & pitch preservation |
| Rotate, flip, transform, PiP | Exists | `EffectBuilder.kt` `MatrixTransformation`, `PipPresetsPanel.kt` |
| Replace clip (keep duration/effects/keyframes) | Exists | Available via clip replacement/relink workflow (`MediaRelinkProbe`, `EditorViewModel`) |
| Crop (project aspect ratio) | Exists | Project aspect ratio selector (`9:16`, `16:9`, `1:1`, `4:5`, etc.) |
| Free frame Crop (zoom, straighten, pan) | Added | `CropPanel` (`ToolPanel.kt`) now includes Zoom (1–3x), Straighten (−45° to +45°), Pan X/Y, and Reset Frame with undo/redo |
| Canvas background (color/gradient/blur/image) | Partial / Gap | Black/letterbox and fill-frame pan exist; full gradient/blurred-video canvas backing requires multi-pass compositor integration |
| Clip animations (In / Out / Combo) | Exists (Text) / Partial (Video) | Text `animationIn`/`animationOut` + `wordStaggerMs` exist; clip transitions cover clip-edge motion |
| Audio mixer, EQ, compressor, denoise, loudness | Exists | `AudioMixerPanel`, `AudioEffectsEngine`, DeepFilterNet 3, EBU R128 |
| Voice effects (robot, deep, high, echo, reverb, radio, telephone) | Added & Wired | `ArkVoiceEffects.kt` wired into `AudioMixerPanel` track effects card + `AudioMixerDelegate.applyVoiceEffectPreset` |
| Extract / detach audio from video | Exists | `FFmpegEngine.extractAudioToWav`, `splitClipToMonoSources` |
| Beat detection & snap-to-beat | Exists | `BeatDetectionEngine`, `BeatSyncPanel`, `snapToBeat` setting |
| Sound effects pack | Added & Wired | `ArkSfxGenerator.kt` (8 original synthesized 44.1kHz WAV SFX) wired into `AudioPanel` with category chips & timeline insertion |
| Stickers with categories | Exists | `StickerPickerPanel.kt` (Emoji, Shapes, Arrows, Social, Custom) |
| Color Adjust (14 controls + before/after + apply-to-all) | Exists + Expanded | Existing color wheels/curves/HSL/LUT + `WHITES`, `BLACKS`, `FADE` shaders + Before/After & Apply-to-All in `ColorGradingPanel` |
| 30+ filter presets | Added & Wired | `ArkFilterPresets.kt` (32 presets across Cinematic, Film, Vivid, Moody) wired as default `FILTERS` tab in `ColorGradingPanel` |
| Retouch (skin smoothing + brightening, off by default) | Added | `EffectType.RETOUCH` bilateral-style GLSL shader in `ArkTrendingShaders.kt` |
| Chroma key, masks, 18 blend modes, keyframes | Exists | `EffectShaders`, `MaskEditorPanel`, `KeyframeCurveEditor` |
| Smooth slow motion (frame blending) | Not possible in this round | Removed RIFE AI stub per rules; hardware frame-blending shader pass needs real multi-frame texture ring buffer in Media3 compositor |
| Split screen / collage layouts | Partial | `FOUR_SPLIT`, `NINE_SPLIT`, `MIRROR_QUAD` GPU lens shaders added; dedicated multi-source collage template builder is queued |
| Cover picker (frame + title + export) | Exists (frame grab) | Frame grab export exists in `ExportSheet` |
| Preview color picker | Partial | Chroma key R/G/B parameters exist; live tap-to-sample eyedropper overlay needs GPU readback on real device |
| Custom font import | Exists | `FontRegistry.kt` + bundled Poppins/Inter OFL fonts |
| Text styles (stroke, shadow, background, gradient) & presets | Exists | `TextOverlay` model + `TextTemplateGallery` |
| Opacity, volume, copy/paste attributes, multi-select, zoom, frame step, full-screen preview | Exists | `EditorViewModel`, `TimelineEditing`, `PreviewPanel` |
| 55 new trending GPU effects (93 total) | Added | `ArkTrendingShaders.kt`, flash-safety warnings on `STROBE_FLASH`/`VHS_REWIND`/`SIGNAL_LOSS` |
| 33 offline JSON templates | Added | `app/src/main/assets/templates/templates.json`, `ArkTemplateLibrary.kt`, `TemplatesScreen.kt` |
| Offline AI Prompt Hub (100 prompts) | Added | `app/src/main/assets/prompts.json`, `PromptHubScreen.kt` |
| 3 live Liquid Glass themes | Added | `ArkTheme.kt`, `LiquidGlass.kt`, `ThemeLabScreen.kt` |
