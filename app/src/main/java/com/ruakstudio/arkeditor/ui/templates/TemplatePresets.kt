package com.ruakstudio.arkeditor.ui.templates

import com.ruakstudio.arkeditor.engine.ArkBuiltInTemplate
import com.ruakstudio.arkeditor.engine.ArkTemplateSlot
import com.ruakstudio.arkeditor.engine.ArkTemplateText
import com.ruakstudio.arkeditor.model.AspectRatio
import com.ruakstudio.arkeditor.model.EffectType
import com.ruakstudio.arkeditor.model.TransitionType

/** Visual language of an intro / look preset card. */
enum class PresetGlyph {
    DOT_BLUR,
    HALFTONE,
    LENS_BLUR,
    WARM_SUN,
    NEON_NIGHT,
    MOODY_MATTE,
    FILM_GRAIN,
    PRISM,
}

/** Visual language of a transition card. */
enum class TransitionGlyph {
    WHIP_PAN,
    ZOOM_BLUR,
    FLASH_CUT,
    GLITCH_SLICE,
    CROSS_DISSOLVE,
    LIGHT_LEAK,
    FILM_BURN,
}

/**
 * An intro / look preset: a filter look plus an optional opening effect, wired
 * straight into the editor pipeline through [toTemplate].
 */
data class IntroPreset(
    val id: String,
    val name: String,
    val tagline: String,
    val filterPresetId: String,
    val effectType: EffectType?,
    val effectIntensity: Float,
    val transitionType: TransitionType,
    val transitionDurationMs: Long,
    val glyph: PresetGlyph,
)

/** A transition preset, wired straight into the editor pipeline through [toTemplate]. */
data class TransitionPreset(
    val id: String,
    val name: String,
    val tagline: String,
    val transitionType: TransitionType,
    val durationMs: Long,
    val glyph: TransitionGlyph,
)

object IntroPresetLibrary {
    val all: List<IntroPreset> = listOf(
        IntroPreset(
            id = "dot_dot_blur_in",
            name = "Dot-Dot Blur-In",
            tagline = "Halftone dot blur that resolves sharply into the clip",
            filterPresetId = "social_crisp",
            effectType = EffectType.MOSAIC,
            effectIntensity = 0.35f,
            transitionType = TransitionType.CROSS_ZOOM,
            transitionDurationMs = 420L,
            glyph = PresetGlyph.DOT_BLUR,
        ),
        IntroPreset(
            id = "halftone_reveal",
            name = "Halftone Reveal",
            tagline = "Print-style dot screen that dissolves into full colour",
            filterPresetId = "film_faded_90s",
            effectType = EffectType.PIXELATE,
            effectIntensity = 0.3f,
            transitionType = TransitionType.MOSAIC_REVEAL,
            transitionDurationMs = 500L,
            glyph = PresetGlyph.HALFTONE,
        ),
        IntroPreset(
            id = "lens_blur_in",
            name = "Lens Blur-In",
            tagline = "Rack-focus blur that snaps into a clean wide shot",
            filterPresetId = "cine_anamorphic",
            effectType = EffectType.GAUSSIAN_BLUR,
            effectIntensity = 0.4f,
            transitionType = TransitionType.DREAMY,
            transitionDurationMs = 480L,
            glyph = PresetGlyph.LENS_BLUR,
        ),
        IntroPreset(
            id = "cinematic_warmth",
            name = "Cinematic Warmth",
            tagline = "Golden-hour warmth with soft halation and gentle grain",
            filterPresetId = "cine_sunset",
            effectType = null,
            effectIntensity = 0f,
            transitionType = TransitionType.DISSOLVE,
            transitionDurationMs = 500L,
            glyph = PresetGlyph.WARM_SUN,
        ),
        IntroPreset(
            id = "neon_night",
            name = "Neon Night",
            tagline = "Magenta-cyan night grade with a prismatic edge glow",
            filterPresetId = "social_neon",
            effectType = EffectType.RGB_SPLIT,
            effectIntensity = 0.25f,
            transitionType = TransitionType.GLITCH,
            transitionDurationMs = 320L,
            glyph = PresetGlyph.NEON_NIGHT,
        ),
        IntroPreset(
            id = "moody_matte",
            name = "Moody Matte",
            tagline = "Lifted blacks, muted colour and a slow film burn",
            filterPresetId = "mood_dark",
            effectType = EffectType.FILM_GRAIN,
            effectIntensity = 0.3f,
            transitionType = TransitionType.BURN,
            transitionDurationMs = 560L,
            glyph = PresetGlyph.MOODY_MATTE,
        ),
        IntroPreset(
            id = "grain_35mm",
            name = "35mm Grain",
            tagline = "Warm 35mm stock with moving grain and gate weave",
            filterPresetId = "film_kodak",
            effectType = EffectType.FILM_GRAIN,
            effectIntensity = 0.45f,
            transitionType = TransitionType.CROSS_WARP,
            transitionDurationMs = 380L,
            glyph = PresetGlyph.FILM_GRAIN,
        ),
        IntroPreset(
            id = "prism_sheen",
            name = "Prism Sheen",
            tagline = "Iridescent light sweep across the first frame",
            filterPresetId = "social_glow",
            effectType = EffectType.CHROMATIC_ABERRATION,
            effectIntensity = 0.2f,
            transitionType = TransitionType.LENS_FLARE,
            transitionDurationMs = 460L,
            glyph = PresetGlyph.PRISM,
        ),
    )
}

object TransitionPresetLibrary {
    val all: List<TransitionPreset> = listOf(
        TransitionPreset("whip_pan", "Whip Pan", "Fast directional smear between two clips", TransitionType.CROSS_WARP, 260L, TransitionGlyph.WHIP_PAN),
        TransitionPreset("zoom_blur", "Zoom Blur", "Radial zoom punch with motion blur", TransitionType.CROSS_ZOOM, 320L, TransitionGlyph.ZOOM_BLUR),
        TransitionPreset("flash_cut", "Flash Cut", "White flash frame on the beat", TransitionType.FADE_WHITE, 180L, TransitionGlyph.FLASH_CUT),
        TransitionPreset("glitch_slice", "Glitch Slice", "RGB-split slice stutter", TransitionType.GLITCH, 240L, TransitionGlyph.GLITCH_SLICE),
        TransitionPreset("cross_dissolve", "Cross Dissolve", "Soft classic dissolve", TransitionType.DISSOLVE, 500L, TransitionGlyph.CROSS_DISSOLVE),
        TransitionPreset("light_leak", "Light Leak", "Warm leak blooming across the cut", TransitionType.LENS_FLARE, 420L, TransitionGlyph.LIGHT_LEAK),
        TransitionPreset("film_burn", "Film Burn", "Scorched film burn into the next clip", TransitionType.BURN, 560L, TransitionGlyph.FILM_BURN),
    )
}

/** Three 9:16 slots so a preset or transition opens as a real, editable project. */
private fun presetSlots(): List<ArkTemplateSlot> = listOf(
    ArkTemplateSlot(index = 0, label = "Opening clip", durationMs = 2_600L),
    ArkTemplateSlot(index = 1, label = "Second clip", durationMs = 2_600L),
    ArkTemplateSlot(index = 2, label = "Closing clip", durationMs = 2_600L),
)

fun IntroPreset.toTemplate(): ArkBuiltInTemplate = ArkBuiltInTemplate(
    id = "preset_$id",
    name = name,
    category = "Intro Blur & Look Presets",
    description = tagline,
    aspectRatio = AspectRatio.RATIO_9_16,
    transitionType = transitionType,
    transitionDurationMs = transitionDurationMs,
    effectType = effectType,
    effectIntensity = effectIntensity,
    filterPresetId = filterPresetId,
    slots = presetSlots(),
    texts = listOf(ArkTemplateText(text = "YOUR TITLE", startMs = 300L, endMs = 2_300L, y = 0.42f, style = "title")),
)

fun TransitionPreset.toTemplate(): ArkBuiltInTemplate = ArkBuiltInTemplate(
    id = "transition_$id",
    name = name,
    category = "Transitions",
    description = tagline,
    aspectRatio = AspectRatio.RATIO_9_16,
    transitionType = transitionType,
    transitionDurationMs = durationMs,
    effectType = null,
    effectIntensity = 0f,
    filterPresetId = "",
    slots = presetSlots(),
    texts = emptyList(),
)