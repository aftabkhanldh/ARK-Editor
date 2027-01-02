package com.ruakstudio.arkeditor.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.engine.ArkAnimationLevel
import com.ruakstudio.arkeditor.engine.ArkCornerStyle
import com.ruakstudio.arkeditor.engine.ArkHapticStrength
import com.ruakstudio.arkeditor.engine.ArkLiveEngine
import com.ruakstudio.arkeditor.engine.ArkLiveQuality
import com.ruakstudio.arkeditor.engine.ArkThemePreset

enum class ArkIconStyle {
    FROSTED,
    METALLIC,
    NEON,
}

@Immutable
data class ArkThemeSpec(
    val preset: ArkThemePreset,
    val displayName: String,
    val tagline: String,
    val background: Color,
    val backgroundDeep: Color,
    val auroraA: Color,
    val auroraB: Color,
    val auroraC: Color,
    val auroraD: Color,
    val glassBase: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val panel: Color,
    val panelRaised: Color,
    val panelHighest: Color,
    val cardStroke: Color,
    val cardStrokeStrong: Color,
    val text: Color,
    val subtext: Color,
    val subtextStrong: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val onPrimary: Color,
    val baseCornerDp: Dp,
    val sheetCornerDp: Dp,
    val iconStyle: ArkIconStyle,
    val motionDurationMs: Int,
    val springDamping: Float,
    val springStiffness: Float,
    val filmStripAccent: Boolean,
    val outlineGlowAlpha: Float,
    val isLight: Boolean = false,
)

@Immutable
data class ArkRuntimeTheme(
    val spec: ArkThemeSpec,
    val accent: Color,
    val glassIntensity: Float,
    val blurStrength: Float,
    val cornerStyle: ArkCornerStyle,
    val reduceTransparency: Boolean,
    val animationLevel: ArkAnimationLevel,
    val hapticStrength: ArkHapticStrength,
    val uiSoundsEnabled: Boolean,
    val allowGlassEffects: Boolean,
    val systemAnimationsEnabled: Boolean,
    val pauseAmbientMotion: Boolean,
    val liveEngine: ArkLiveEngine = ArkLiveEngine.OFF,
    /** Frame budget for the Live Canvas Engine; 2 GB RAM devices default to LOW_20. */
    val liveQuality: ArkLiveQuality = ArkLiveQuality.BALANCED_30,
    /** Animated refractive glass borders + press-burst feedback on chrome surfaces. */
    val animatedBorders: Boolean = true,
) {
    /** Milliseconds between Live Canvas Engine frames, honouring the quality cap. */
    val liveFrameIntervalMs: Long
        get() = when (liveQuality) {
            ArkLiveQuality.LOW_20 -> 50L
            ArkLiveQuality.BALANCED_30 -> 33L
        }

    /** True when the canvas may animate at all (off-screen, battery saver, reduced motion). */
    val liveCanvasAnimating: Boolean
        get() = ambientMotionEnabled && liveEngine != ArkLiveEngine.OFF

    val cardCorner: Dp
        get() = when (cornerStyle) {
            ArkCornerStyle.SHARP -> (spec.baseCornerDp * 0.45f).coerceAtLeast(6.dp)
            ArkCornerStyle.SOFT -> spec.baseCornerDp
            ArkCornerStyle.ROUND -> (spec.baseCornerDp * 1.25f).coerceAtMost(28.dp)
        }

    val sheetCorner: Dp
        get() = when (cornerStyle) {
            ArkCornerStyle.SHARP -> (spec.sheetCornerDp * 0.5f).coerceAtLeast(10.dp)
            ArkCornerStyle.SOFT -> spec.sheetCornerDp
            ArkCornerStyle.ROUND -> (spec.sheetCornerDp * 1.15f).coerceAtMost(32.dp)
        }

    val buttonCorner: Dp
        get() = when (cornerStyle) {
            ArkCornerStyle.SHARP -> 8.dp
            ArkCornerStyle.SOFT -> 14.dp
            ArkCornerStyle.ROUND -> 24.dp
        }

    val motionEnabled: Boolean
        get() = systemAnimationsEnabled && animationLevel != ArkAnimationLevel.OFF

    val ambientMotionEnabled: Boolean
        get() = motionEnabled && !pauseAmbientMotion && animationLevel == ArkAnimationLevel.FULL

    fun scaledDuration(baseMs: Int): Int = when {
        !systemAnimationsEnabled || animationLevel == ArkAnimationLevel.OFF -> 0
        animationLevel == ArkAnimationLevel.REDUCED -> (baseMs * 0.55f).toInt().coerceAtLeast(60)
        else -> ((baseMs * spec.motionDurationMs) / 200f).toInt().coerceIn(80, 320)
    }

    fun <T> arkSpring() = spring<T>(
        dampingRatio = spec.springDamping,
        stiffness = spec.springStiffness,
    )

    fun <T> arkTween(baseMs: Int = 200) = tween<T>(
        durationMillis = scaledDuration(baseMs),
        easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
    )
}

object ArkThemeCatalog {
    val LiquidLight = ArkThemeSpec(
        preset = ArkThemePreset.LIQUID_LIGHT,
        displayName = "Liquid Glass",
        tagline = "Pearl glass with violet and teal light",
        background = Color(0xFFF1EFFC),
        backgroundDeep = Color(0xFFE5E6F6),
        auroraA = Color(0xFFA892FF),
        auroraB = Color(0xFF6FD9D8),
        auroraC = Color(0xFFFF9EC0),
        auroraD = Color(0xFF8FB4FF),
        glassBase = Color(0xFFFFFFFF),
        glassBorderTop = Color(0xFFFFFFFF),
        glassBorderBottom = Color(0x55FFFFFF),
        panel = Color(0xFFF4F2FD),
        panelRaised = Color(0xFFFFFFFF),
        panelHighest = Color(0xFFE9E7F8),
        cardStroke = Color(0x335B46E8),
        cardStrokeStrong = Color(0x665B46E8),
        text = Color(0xFF1D1940),
        subtext = Color(0xFF5F5A82),
        subtextStrong = Color(0xFF393459),
        primary = Color(0xFF5B46E8),
        secondary = Color(0xFF12828F),
        tertiary = Color(0xFFC0407A),
        success = Color(0xFF1B7F4B),
        warning = Color(0xFF9A6200),
        danger = Color(0xFFC62850),
        onPrimary = Color(0xFFFFFFFF),
        baseCornerDp = 24.dp,
        sheetCornerDp = 30.dp,
        iconStyle = ArkIconStyle.FROSTED,
        motionDurationMs = 200,
        springDamping = 0.75f,
        springStiffness = Spring.StiffnessMediumLow,
        filmStripAccent = false,
        outlineGlowAlpha = 0.35f,
        isLight = true,
    )

    /** Liquid Prism Flow — iridescent glass light ribbons, refractive bokeh, floating dust. */
    val PrismFlow = ArkThemeSpec(
        preset = ArkThemePreset.AURORA_GLASS,
        displayName = "Liquid Prism Flow",
        tagline = "Iridescent glass ribbons and refractive bokeh",
        background = Color(0xFF0B0A24),
        backgroundDeep = Color(0xFF05041A),
        auroraA = Color(0xFF8B6BFF),
        auroraB = Color(0xFF3FE0FF),
        auroraC = Color(0xFFFF5FD2),
        auroraD = Color(0xFF7CFFCB),
        glassBase = Color(0xFF17143A),
        glassBorderTop = Color(0x99FFFFFF),
        glassBorderBottom = Color(0x338B6BFF),
        panel = Color(0xFF100E2C),
        panelRaised = Color(0xFF191640),
        panelHighest = Color(0xFF241F58),
        cardStroke = Color(0x338B6BFF),
        cardStrokeStrong = Color(0x993FE0FF),
        text = Color(0xFFF7F4FF),
        subtext = Color(0xFFA79FD8),
        subtextStrong = Color(0xFFD9D2FA),
        primary = Color(0xFF8B6BFF),
        secondary = Color(0xFF3FE0FF),
        tertiary = Color(0xFFFF5FD2),
        success = Color(0xFF7CFFCB),
        warning = Color(0xFFFFD166),
        danger = Color(0xFFFF5F8F),
        onPrimary = Color(0xFF0B0620),
        baseCornerDp = 22.dp,
        sheetCornerDp = 30.dp,
        iconStyle = ArkIconStyle.FROSTED,
        motionDurationMs = 220,
        springDamping = 0.78f,
        springStiffness = Spring.StiffnessMediumLow,
        filmStripAccent = false,
        outlineGlowAlpha = 0.5f,
        isLight = false,
    )

    /** Cyber Grid Scan — perspective neon grid, sweeping scan beam, pulsing data nodes. */
    val CyberGrid = ArkThemeSpec(
        preset = ArkThemePreset.AURORA_GLASS,
        displayName = "Cyber Grid Scan",
        tagline = "Perspective neon grid with a sweeping scan beam",
        background = Color(0xFF04100F),
        backgroundDeep = Color(0xFF010807),
        auroraA = Color(0xFF00E5FF),
        auroraB = Color(0xFFB6FF3D),
        auroraC = Color(0xFF00FFA6),
        auroraD = Color(0xFF2D6BFF),
        glassBase = Color(0xFF0A1A1C),
        glassBorderTop = Color(0x7700E5FF),
        glassBorderBottom = Color(0x2200FFA6),
        panel = Color(0xFF061416),
        panelRaised = Color(0xFF0C2226),
        panelHighest = Color(0xFF123034),
        cardStroke = Color(0x3300E5FF),
        cardStrokeStrong = Color(0x9900E5FF),
        text = Color(0xFFF2FFFD),
        subtext = Color(0xFF8FB6B2),
        subtextStrong = Color(0xFFCDEDE8),
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFFB6FF3D),
        tertiary = Color(0xFF00FFA6),
        success = Color(0xFF00FFA6),
        warning = Color(0xFFFFD166),
        danger = Color(0xFFFF4D6D),
        onPrimary = Color(0xFF02100F),
        baseCornerDp = 10.dp,
        sheetCornerDp = 16.dp,
        iconStyle = ArkIconStyle.NEON,
        motionDurationMs = 150,
        springDamping = 0.7f,
        springStiffness = Spring.StiffnessMedium,
        filmStripAccent = true,
        outlineGlowAlpha = 0.6f,
        isLight = false,
    )

    /** Cinema Aurora Wave — sweeping cinema spectrum waves with audio-pulse shimmer. */
    val CinemaAurora = ArkThemeSpec(
        preset = ArkThemePreset.AURORA_GLASS,
        displayName = "Cinema Aurora Wave",
        tagline = "Sweeping cinema spectrum with audio-pulse shimmer",
        background = Color(0xFF050A1C),
        backgroundDeep = Color(0xFF02040F),
        auroraA = Color(0xFF35F5A5),
        auroraB = Color(0xFFFF4FD8),
        auroraC = Color(0xFF4FC3FF),
        auroraD = Color(0xFF9B6BFF),
        glassBase = Color(0xFF0D1630),
        glassBorderTop = Color(0x7735F5A5),
        glassBorderBottom = Color(0x334FC3FF),
        panel = Color(0xFF08101F),
        panelRaised = Color(0xFF0E1A31),
        panelHighest = Color(0xFF152442),
        cardStroke = Color(0x3335F5A5),
        cardStrokeStrong = Color(0x994FC3FF),
        text = Color(0xFFF4F8FF),
        subtext = Color(0xFF93A6CC),
        subtextStrong = Color(0xFFC9D8F5),
        primary = Color(0xFF35F5A5),
        secondary = Color(0xFF4FC3FF),
        tertiary = Color(0xFFFF4FD8),
        success = Color(0xFF35F5A5),
        warning = Color(0xFFFFD166),
        danger = Color(0xFFFF4F7A),
        onPrimary = Color(0xFF02120B),
        baseCornerDp = 20.dp,
        sheetCornerDp = 28.dp,
        iconStyle = ArkIconStyle.FROSTED,
        motionDurationMs = 200,
        springDamping = 0.76f,
        springStiffness = Spring.StiffnessMediumLow,
        filmStripAccent = false,
        outlineGlowAlpha = 0.45f,
        isLight = false,
    )

    val AuroraGlass = ArkThemeSpec(
        preset = ArkThemePreset.AURORA_GLASS,
        displayName = "Aurora Glass",
        tagline = "Deep navy aurora with frosted layered glass",
        background = Color(0xFF070B1A),
        backgroundDeep = Color(0xFF04060F),
        auroraA = Color(0xFF6B3FFF),
        auroraB = Color(0xFF00B4E6),
        auroraC = Color(0xFFD83B8E),
        auroraD = Color(0xFFFF7A3D),
        glassBase = Color(0xFF141D36),
        glassBorderTop = Color(0x88FFFFFF),
        glassBorderBottom = Color(0x28A7C2FF),
        panel = Color(0xFF0D1429),
        panelRaised = Color(0xFF151F3A),
        panelHighest = Color(0xFF1F2B4D),
        cardStroke = Color(0x33B8CCFF),
        cardStrokeStrong = Color(0x669AC5FF),
        text = Color(0xFFF5F8FF),
        subtext = Color(0xFF9FB0D1),
        subtextStrong = Color(0xFFCCD9F2),
        primary = Color(0xFF47D4FF),
        secondary = Color(0xFFA97BFF),
        tertiary = Color(0xFFFF9B6A),
        success = Color(0xFF6EE7A8),
        warning = Color(0xFFFFC86A),
        danger = Color(0xFFFF6B8E),
        onPrimary = Color(0xFF04101C),
        baseCornerDp = 18.dp,
        sheetCornerDp = 26.dp,
        iconStyle = ArkIconStyle.FROSTED,
        motionDurationMs = 200,
        springDamping = 0.78f,
        springStiffness = Spring.StiffnessMediumLow,
        filmStripAccent = false,
        outlineGlowAlpha = 0.35f,
    )

    val GoldenHour = ArkThemeSpec(
        preset = ArkThemePreset.GOLDEN_HOUR,
        displayName = "Golden Hour",
        tagline = "Obsidian & warm amber-gold with metallic reel accents",
        background = Color(0xFF090705),
        backgroundDeep = Color(0xFF040302),
        auroraA = Color(0xFFB86B1A),
        auroraB = Color(0xFFE9A93B),
        auroraC = Color(0xFF6E3512),
        auroraD = Color(0xFFFFCC72),
        glassBase = Color(0xFF1D160E),
        glassBorderTop = Color(0xAAFFD58A),
        glassBorderBottom = Color(0x30C78E38),
        panel = Color(0xFF120D08),
        panelRaised = Color(0xFF1C140C),
        panelHighest = Color(0xFF281D11),
        cardStroke = Color(0x38E5B35C),
        cardStrokeStrong = Color(0x78FFD080),
        text = Color(0xFFFFF7E8),
        subtext = Color(0xFFC2A985),
        subtextStrong = Color(0xFFE8D3B3),
        primary = Color(0xFFFFBF57),
        secondary = Color(0xFFFF8F4A),
        tertiary = Color(0xFFE9D2A6),
        success = Color(0xFF9BE07E),
        warning = Color(0xFFFFC14D),
        danger = Color(0xFFFF6D5C),
        onPrimary = Color(0xFF180E02),
        baseCornerDp = 14.dp,
        sheetCornerDp = 22.dp,
        iconStyle = ArkIconStyle.METALLIC,
        motionDurationMs = 260,
        springDamping = 0.88f,
        springStiffness = Spring.StiffnessLow,
        filmStripAccent = true,
        outlineGlowAlpha = 0.42f,
    )

    val NeonReel = ArkThemeSpec(
        preset = ArkThemePreset.NEON_REEL,
        displayName = "Neon Reel",
        tagline = "Near-black cinema with glowing magenta & electric cyan",
        background = Color(0xFF05040A),
        backgroundDeep = Color(0xFF020105),
        auroraA = Color(0xFFFF1F9B),
        auroraB = Color(0xFF00F0FF),
        auroraC = Color(0xFF7B2FFF),
        auroraD = Color(0xFFFF4F7A),
        glassBase = Color(0xFF120B22),
        glassBorderTop = Color(0xAA00F0FF),
        glassBorderBottom = Color(0x66FF2DAA),
        panel = Color(0xFF0B0714),
        panelRaised = Color(0xFF140D24),
        panelHighest = Color(0xFF1E1436),
        cardStroke = Color(0x44FF39AE),
        cardStrokeStrong = Color(0x9900F0FF),
        text = Color(0xFFFAF5FF),
        subtext = Color(0xFFB5A4D9),
        subtextStrong = Color(0xFFE0D4FF),
        primary = Color(0xFF00F0FF),
        secondary = Color(0xFFFF2DA6),
        tertiary = Color(0xFFB86BFF),
        success = Color(0xFF2FFFB3),
        warning = Color(0xFFFFD84D),
        danger = Color(0xFFFF3B6B),
        onPrimary = Color(0xFF040A10),
        baseCornerDp = 12.dp,
        sheetCornerDp = 20.dp,
        iconStyle = ArkIconStyle.NEON,
        motionDurationMs = 135,
        springDamping = 0.68f,
        springStiffness = Spring.StiffnessMedium,
        filmStripAccent = true,
        outlineGlowAlpha = 0.65f,
    )

    val all: List<ArkThemeSpec> = listOf(LiquidLight, AuroraGlass, GoldenHour, NeonReel)

    fun forPreset(preset: ArkThemePreset): ArkThemeSpec = when (preset) {
        ArkThemePreset.LIQUID_LIGHT -> LiquidLight
        ArkThemePreset.AURORA_GLASS -> AuroraGlass
        ArkThemePreset.GOLDEN_HOUR -> GoldenHour
        ArkThemePreset.NEON_REEL -> NeonReel
    }

    /**
     * Full-environment sync: picking a Live Canvas Engine mode swaps the whole
     * palette (backdrop, glass tints, borders, accent, motion feel), not just a
     * wallpaper layer. `OFF` keeps the user's chosen Theme Lab preset.
     */
    fun forEngine(engine: ArkLiveEngine): ArkThemeSpec? = when (engine) {
        ArkLiveEngine.OFF -> null
        ArkLiveEngine.LIQUID_PRISM -> PrismFlow
        ArkLiveEngine.CYBER_GRID -> CyberGrid
        ArkLiveEngine.CINEMA_AURORA -> CinemaAurora
    }

    val accentSwatches: List<Pair<String, Color>> = listOf(
        "" to Color.Unspecified,
        "#47D4FF" to Color(0xFF47D4FF),
        "#A97BFF" to Color(0xFFA97BFF),
        "#FFBF57" to Color(0xFFFFBF57),
        "#FF2DA6" to Color(0xFFFF2DA6),
        "#2FFFB3" to Color(0xFF2FFFB3),
        "#FF7A59" to Color(0xFFFF7A59),
    )

    fun parseColorOrNull(hex: String): Color? {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6 && clean.length != 8) return null
        val full = if (clean.length == 6) "FF$clean" else clean
        return full.toLongOrNull(16)?.let { Color(it.toULong() shl 32) }
    }
}

/**
 * Pearlescent light-mode twin of any spec. Accent hues are preserved (so a
 *     * Live Engine mode still reads as itself in Light mode) while every
 *     * structural token flips to airy frosted glass with dark ink typography.
 */
fun ArkThemeSpec.lightVariant(): ArkThemeSpec {
    if (isLight) return this
    return copy(
        background = Color(0xFFF3F1FC),
        backgroundDeep = Color(0xFFE6E8F8),
        glassBase = Color(0xFFFFFFFF),
        glassBorderTop = Color(0xFFFFFFFF),
        glassBorderBottom = Color(0x66FFFFFF),
        panel = Color(0xFFF6F4FE),
        panelRaised = Color(0xFFFFFFFF),
        panelHighest = Color(0xFFEAE8FA),
        cardStroke = Color(0x335B46E8),
        cardStrokeStrong = Color(0x665B46E8),
        text = Color(0xFF1D1940),
        subtext = Color(0xFF5F5A82),
        subtextStrong = Color(0xFF393459),
        primary = primary.readableOnLight(),
        secondary = secondary.readableOnLight(),
        tertiary = tertiary.readableOnLight(),
        success = Color(0xFF1B7F4B),
        warning = Color(0xFF9A6200),
        danger = Color(0xFFC62850),
        onPrimary = Color(0xFFFFFFFF),
        outlineGlowAlpha = 0.35f,
        isLight = true,
    )
}

/** Darkens a neon accent just enough to stay legible on pearlescent glass. */
fun Color.readableOnLight(): Color {
    val luma = 0.2126f * red + 0.7152f * green + 0.0722f * blue
    if (luma <= 0.45f) return this
    val scale = 0.45f / luma
    return Color(red * scale, green * scale, blue * scale, alpha)
}

val LocalArkTheme = staticCompositionLocalOf {
    ArkRuntimeTheme(
        spec = ArkThemeCatalog.AuroraGlass,
        accent = ArkThemeCatalog.AuroraGlass.primary,
        glassIntensity = 0.72f,
        blurStrength = 0.65f,
        cornerStyle = ArkCornerStyle.SOFT,
        reduceTransparency = false,
        animationLevel = ArkAnimationLevel.FULL,
        hapticStrength = ArkHapticStrength.MEDIUM,
        uiSoundsEnabled = false,
        allowGlassEffects = true,
        systemAnimationsEnabled = true,
        pauseAmbientMotion = false,
        liveQuality = ArkLiveQuality.BALANCED_30,
        animatedBorders = true,
    )
}

fun arkTypography(): Typography = Typography(
    displayLarge = TextStyle(fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 42.sp),
    displayMedium = TextStyle(fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineLarge = TextStyle(fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    headlineMedium = TextStyle(fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    headlineSmall = TextStyle(fontFamily = ArkFonts.Display, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp),
    titleLarge = TextStyle(fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontFamily = ArkFonts.Display, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontFamily = ArkFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = ArkFonts.Body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = ArkFonts.Body, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = ArkFonts.Body, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = ArkFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = ArkFonts.Body, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp),
    labelSmall = TextStyle(fontFamily = ArkFonts.Body, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp),
)

fun arkColorScheme(spec: ArkThemeSpec, accent: Color, highContrast: Boolean) =
    if (spec.isLight && !highContrast) {
        lightColorScheme(
            primary = accent,
            onPrimary = spec.onPrimary,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = accent,
            secondary = spec.secondary,
            onSecondary = Color.White,
            secondaryContainer = spec.secondary.copy(alpha = 0.14f),
            onSecondaryContainer = spec.secondary,
            tertiary = spec.tertiary,
            onTertiary = Color.White,
            tertiaryContainer = spec.tertiary.copy(alpha = 0.14f),
            onTertiaryContainer = spec.tertiary,
            error = spec.danger,
            onError = Color.White,
            errorContainer = spec.danger.copy(alpha = 0.14f),
            onErrorContainer = spec.danger,
            background = spec.background,
            onBackground = spec.text,
            surface = spec.panel,
            onSurface = spec.text,
            surfaceVariant = spec.panelRaised,
            onSurfaceVariant = spec.subtextStrong,
            outline = spec.cardStrokeStrong,
            outlineVariant = spec.cardStroke,
            surfaceDim = spec.backgroundDeep,
            surfaceBright = spec.panelRaised,
            surfaceContainerLowest = spec.panelRaised,
            surfaceContainerLow = spec.panel,
            surfaceContainer = spec.panel,
            surfaceContainerHigh = spec.panelHighest,
            surfaceContainerHighest = spec.panelHighest,
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = spec.onPrimary,
            primaryContainer = accent.copy(alpha = if (highContrast) 0.9f else 0.22f),
            onPrimaryContainer = if (highContrast) spec.onPrimary else accent,
            secondary = spec.secondary,
            onSecondary = spec.onPrimary,
            secondaryContainer = spec.secondary.copy(alpha = 0.22f),
            onSecondaryContainer = spec.secondary,
            tertiary = spec.tertiary,
            onTertiary = spec.onPrimary,
            tertiaryContainer = spec.tertiary.copy(alpha = 0.20f),
            onTertiaryContainer = spec.tertiary,
            error = spec.danger,
            onError = spec.onPrimary,
            errorContainer = spec.danger.copy(alpha = 0.24f),
            onErrorContainer = spec.danger,
            background = if (highContrast) Color(0xFF03040A) else spec.background,
            onBackground = if (highContrast) Color.White else spec.text,
            surface = if (highContrast) Color(0xFF060812) else spec.panel,
            onSurface = if (highContrast) Color.White else spec.text,
            surfaceVariant = spec.panelRaised,
            onSurfaceVariant = if (highContrast) Color(0xFFF4F7FF) else spec.subtextStrong,
            outline = if (highContrast) Color.White else spec.cardStrokeStrong,
            outlineVariant = spec.cardStroke,
            surfaceDim = spec.backgroundDeep,
            surfaceBright = spec.panelHighest,
            surfaceContainerLowest = spec.backgroundDeep,
            surfaceContainerLow = spec.panel,
            surfaceContainer = spec.panel,
            surfaceContainerHigh = spec.panelRaised,
            surfaceContainerHighest = spec.panelHighest,
        )
    }

fun arkShapes(runtime: ArkRuntimeTheme): Shapes = Shapes(
    extraSmall = RoundedCornerShape((runtime.cardCorner * 0.4f).coerceAtLeast(4.dp)),
    small = RoundedCornerShape((runtime.cardCorner * 0.65f).coerceAtLeast(6.dp)),
    medium = RoundedCornerShape(runtime.cardCorner),
    large = RoundedCornerShape(runtime.sheetCorner),
    extraLarge = RoundedCornerShape(runtime.sheetCorner),
)
