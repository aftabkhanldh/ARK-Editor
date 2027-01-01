package com.ruakstudio.arkeditor.engine

import com.ruakstudio.arkeditor.model.Effect
import com.ruakstudio.arkeditor.model.EffectType

/**
 * 32 built-in filter presets expressed strictly via real Adjust parameters
 * so users can inspect, tweak, hold before/after, and apply them to all clips.
 */
data class ArkFilterPreset(
    val id: String,
    val name: String,
    val category: String,
    val exposure: Float = 0f,
    val contrast: Float = 1f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val whites: Float = 0.5f,
    val blacks: Float = 0.5f,
    val saturation: Float = 1f,
    val vibrance: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val sharpness: Float = 0f,
    val fade: Float = 0f,
    val vignette: Float = 0f,
    val grain: Float = 0f,
) {
    fun toEffects(): List<Effect> = buildList {
        if (exposure != 0f) add(Effect(type = EffectType.EXPOSURE, params = mapOf("value" to exposure)))
        if (contrast != 1f) add(Effect(type = EffectType.CONTRAST, params = mapOf("value" to contrast)))
        if (highlights != 0f) add(Effect(type = EffectType.HIGHLIGHTS, params = mapOf("value" to highlights)))
        if (shadows != 0f) add(Effect(type = EffectType.SHADOWS, params = mapOf("value" to shadows)))
        if (whites != 0.5f) add(Effect(type = EffectType.WHITES, params = mapOf("intensity" to whites)))
        if (blacks != 0.5f) add(Effect(type = EffectType.BLACKS, params = mapOf("intensity" to blacks)))
        if (saturation != 1f) add(Effect(type = EffectType.SATURATION, params = mapOf("value" to saturation)))
        if (vibrance != 0f) add(Effect(type = EffectType.VIBRANCE, params = mapOf("value" to vibrance)))
        if (temperature != 0f) add(Effect(type = EffectType.TEMPERATURE, params = mapOf("value" to temperature)))
        if (tint != 0f) add(Effect(type = EffectType.TINT, params = mapOf("value" to tint)))
        if (sharpness > 0f) add(Effect(type = EffectType.SHARPEN, params = mapOf("strength" to sharpness)))
        if (fade > 0f) add(Effect(type = EffectType.FADE, params = mapOf("intensity" to fade)))
        if (vignette > 0f) add(Effect(type = EffectType.VIGNETTE, params = mapOf("intensity" to vignette, "radius" to 0.7f)))
        if (grain > 0f) add(Effect(type = EffectType.FILM_GRAIN, params = mapOf("intensity" to grain)))
    }
}

object ArkFilterPresets {
    val all: List<ArkFilterPreset> = listOf(
        // Cinematic (8)
        ArkFilterPreset("cine_teal_orange", "Teal & Orange", "Cinematic", contrast = 1.18f, shadows = -0.15f, saturation = 1.15f, temperature = 0.8f, tint = -0.1f, vignette = 0.35f),
        ArkFilterPreset("cine_blockbuster", "Blockbuster", "Cinematic", contrast = 1.25f, highlights = -0.2f, shadows = 0.1f, vibrance = 0.25f, temperature = -0.4f, vignette = 0.45f),
        ArkFilterPreset("cine_anamorphic", "Anamorphic Blue", "Cinematic", exposure = -0.1f, contrast = 1.15f, temperature = -1.1f, saturation = 0.92f, fade = 0.12f, vignette = 0.4f),
        ArkFilterPreset("cine_dune", "Desert Gold", "Cinematic", exposure = 0.12f, contrast = 1.12f, temperature = 1.6f, saturation = 0.88f, fade = 0.14f, grain = 0.1f),
        ArkFilterPreset("cine_thriller", "Cold Thriller", "Cinematic", exposure = -0.2f, contrast = 1.3f, temperature = -1.4f, saturation = 0.65f, blacks = 0.38f, vignette = 0.5f),
        ArkFilterPreset("cine_noir", "Silver Noir", "Cinematic", contrast = 1.4f, saturation = 0f, blacks = 0.35f, whites = 0.65f, grain = 0.18f, vignette = 0.55f),
        ArkFilterPreset("cine_sunset", "Warm Finale", "Cinematic", exposure = 0.08f, contrast = 1.1f, temperature = 1.8f, tint = 0.18f, vibrance = 0.3f, vignette = 0.3f),
        ArkFilterPreset("cine_matte", "Matte Drama", "Cinematic", contrast = 0.95f, shadows = 0.18f, fade = 0.35f, saturation = 0.82f, grain = 0.12f),

        // Film & Vintage (8)
        ArkFilterPreset("film_kodak", "Warm 35mm", "Film", contrast = 1.08f, temperature = 0.7f, saturation = 1.12f, fade = 0.18f, grain = 0.22f),
        ArkFilterPreset("film_fuji", "Emerald Film", "Film", contrast = 1.05f, temperature = -0.3f, tint = -0.22f, vibrance = 0.22f, fade = 0.15f, grain = 0.16f),
        ArkFilterPreset("film_portra", "Soft Portrait", "Film", exposure = 0.15f, contrast = 0.96f, highlights = -0.2f, shadows = 0.22f, temperature = 0.5f, fade = 0.1f),
        ArkFilterPreset("film_faded_90s", "Faded 90s", "Film", contrast = 0.9f, saturation = 0.78f, fade = 0.42f, temperature = 0.4f, grain = 0.26f),
        ArkFilterPreset("film_sepia_dust", "Antique Sepia", "Film", contrast = 1.05f, saturation = 0.25f, temperature = 2.0f, fade = 0.25f, grain = 0.28f, vignette = 0.48f),
        ArkFilterPreset("film_polaroid", "Instant Fade", "Film", exposure = 0.08f, contrast = 0.94f, temperature = 0.6f, tint = 0.12f, fade = 0.3f, vignette = 0.25f),
        ArkFilterPreset("film_mono_grain", "Grainy B&W", "Film", contrast = 1.22f, saturation = 0f, fade = 0.16f, grain = 0.32f),
        ArkFilterPreset("film_amber", "Amber Tape", "Film", contrast = 1.1f, temperature = 1.5f, saturation = 0.9f, fade = 0.2f, vignette = 0.35f, grain = 0.15f),

        // Vivid & Social (8)
        ArkFilterPreset("social_pop", "Vibrant Pop", "Vivid", contrast = 1.14f, saturation = 1.32f, vibrance = 0.35f, sharpness = 0.3f),
        ArkFilterPreset("social_crisp", "Crisp Clear", "Vivid", contrast = 1.12f, whites = 0.6f, blacks = 0.42f, sharpness = 0.55f, vibrance = 0.18f),
        ArkFilterPreset("social_glow", "Bright Airy", "Vivid", exposure = 0.28f, highlights = -0.15f, shadows = 0.28f, saturation = 1.08f, fade = 0.08f),
        ArkFilterPreset("social_food", "Fresh Food", "Vivid", exposure = 0.12f, contrast = 1.1f, temperature = 0.55f, saturation = 1.28f, sharpness = 0.35f),
        ArkFilterPreset("social_neon", "Night Neon", "Vivid", exposure = -0.05f, contrast = 1.24f, saturation = 1.38f, tint = 0.28f, temperature = -0.9f, vignette = 0.3f),
        ArkFilterPreset("social_summer", "Golden Summer", "Vivid", exposure = 0.14f, contrast = 1.08f, temperature = 1.2f, vibrance = 0.4f),
        ArkFilterPreset("social_arctic", "Arctic Blue", "Vivid", exposure = 0.1f, contrast = 1.1f, temperature = -1.3f, saturation = 1.1f, whites = 0.62f),
        ArkFilterPreset("social_candy", "Pastel Candy", "Vivid", exposure = 0.18f, contrast = 0.92f, tint = 0.22f, fade = 0.22f, vibrance = 0.2f),

        // Portrait & Moody (8)
        ArkFilterPreset("mood_dark", "Moody Dark", "Moody", exposure = -0.26f, contrast = 1.22f, shadows = -0.2f, saturation = 0.78f, vignette = 0.45f),
        ArkFilterPreset("mood_forest", "Deep Forest", "Moody", exposure = -0.12f, contrast = 1.15f, tint = -0.25f, temperature = -0.35f, saturation = 0.84f, fade = 0.15f),
        ArkFilterPreset("mood_rain", "Rainy Day", "Moody", exposure = -0.15f, contrast = 1.06f, temperature = -0.9f, saturation = 0.7f, fade = 0.18f),
        ArkFilterPreset("mood_bronze", "Bronze Skin", "Moody", exposure = 0.05f, contrast = 1.12f, temperature = 1.1f, shadows = 0.12f, saturation = 0.96f),
        ArkFilterPreset("mood_velvet", "Velvet Night", "Moody", exposure = -0.2f, contrast = 1.2f, tint = 0.2f, blacks = 0.38f, vignette = 0.42f),
        ArkFilterPreset("mood_studio", "Clean Studio", "Moody", exposure = 0.08f, contrast = 1.06f, highlights = -0.12f, shadows = 0.18f, sharpness = 0.25f),
        ArkFilterPreset("mood_espresso", "Espresso", "Moody", exposure = -0.14f, contrast = 1.16f, temperature = 1.0f, saturation = 0.75f, fade = 0.18f, vignette = 0.38f),
        ArkFilterPreset("mood_clean_bw", "Classic B&W", "Moody", contrast = 1.18f, saturation = 0f, highlights = -0.05f, shadows = 0.1f, sharpness = 0.2f),
    )
}
