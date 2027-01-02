package com.ruakstudio.arkeditor.ui.themelab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.engine.AppSettings
import com.ruakstudio.arkeditor.engine.AppearanceMode
import com.ruakstudio.arkeditor.engine.ArkAnimationLevel
import com.ruakstudio.arkeditor.engine.ArkCornerStyle
import com.ruakstudio.arkeditor.engine.ArkHapticStrength
import com.ruakstudio.arkeditor.engine.ArkLiveEngine
import com.ruakstudio.arkeditor.engine.ArkLiveQuality
import com.ruakstudio.arkeditor.engine.ArkThemePreset
import com.ruakstudio.arkeditor.ui.glass.GlassChip
import com.ruakstudio.arkeditor.ui.glass.GlassSlider
import com.ruakstudio.arkeditor.ui.glass.GlassSurface
import com.ruakstudio.arkeditor.ui.glass.LiveCanvasControls
import com.ruakstudio.arkeditor.ui.glass.LiquidBadge
import com.ruakstudio.arkeditor.ui.glass.LiquidGlassCard
import com.ruakstudio.arkeditor.ui.glass.LiquidSegmented
import com.ruakstudio.arkeditor.ui.glass.LiquidToggleRow
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.ArkThemeCatalog
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme

/**
 * Theme Lab — appearance mode, palettes, Live Canvas Engine modes and glass tuning.
 *
 * Fixes carried by this rewrite:
 *  - the "Accent colour" heading is its own titled card, so it can never clip;
 *  - the palette swatches and engine cards sit above the dock reserve passed in
 *    `contentPadding`, so nothing hides behind the floating dock;
 *  - the "Off" engine card uses the *current* theme spec instead of borrowing the
 *    light palette, which is what turned it solid white in Dark mode.
 */
@Composable
fun ThemeLabScreen(
    settings: AppSettings,
    onSelectPreset: (ArkThemePreset) -> Unit,
    onSelectAccentHex: (String) -> Unit,
    onGlassIntensityChange: (Float) -> Unit,
    onBlurStrengthChange: (Float) -> Unit,
    onCornerStyleChange: (ArkCornerStyle) -> Unit,
    onReduceTransparencyChange: (Boolean) -> Unit,
    onAnimationLevelChange: (ArkAnimationLevel) -> Unit,
    onHapticStrengthChange: (ArkHapticStrength) -> Unit,
    onUiSoundsChange: (Boolean) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    onSelectLiveEngine: (ArkLiveEngine) -> Unit = {},
    onSelectAppearanceMode: (AppearanceMode) -> Unit = {},
    onLiveQualityChange: (ArkLiveQuality) -> Unit = {},
    onAnimatedBordersChange: (Boolean) -> Unit = {},
) {
    val theme = LocalArkTheme.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Theme Lab", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = theme.spec.text)
                Text(
                    "Appearance, palettes and the Live Canvas Engine — every choice re-skins the whole app.",
                    fontFamily = ArkFonts.Body,
                    fontSize = 12.sp,
                    color = theme.spec.subtext,
                )
            }
        }

        // Appearance mode: Light / Dark / System.
        item {
            LabCard("Appearance") {
                LiquidSegmented(
                    options = listOf(AppearanceMode.LIGHT, AppearanceMode.DARK, AppearanceMode.SYSTEM),
                    selected = settings.appearanceMode,
                    label = { mode ->
                        when (mode) {
                            AppearanceMode.LIGHT -> "Light"
                            AppearanceMode.DARK -> "Dark"
                            AppearanceMode.SYSTEM -> "System"
                            AppearanceMode.HIGH_CONTRAST_DARK -> "Contrast"
                        }
                    },
                    onSelect = onSelectAppearanceMode,
                )
                Text(
                    text = when (settings.appearanceMode) {
                        AppearanceMode.LIGHT -> "Pearlescent glass, dark ink, bright specular rims."
                        AppearanceMode.SYSTEM -> "Follows the phone's light / dark setting."
                        else -> "Deep obsidian glass with luminous refractive edges."
                    },
                    fontFamily = ArkFonts.Body,
                    fontSize = 11.sp,
                    color = theme.spec.subtext,
                )
            }
        }

        // Colour palettes.
        item {
            LabCard("Colour palettes") {
                ArkThemeCatalog.all.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { spec ->
                            val picked = settings.liveEngine == ArkLiveEngine.OFF && settings.themePreset == spec.preset
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        width = if (picked) 2.dp else 1.dp,
                                        color = if (picked) theme.accent else theme.spec.cardStroke,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .arkPressable(label = spec.displayName) {
                                        onSelectLiveEngine(ArkLiveEngine.OFF)
                                        onSelectAccentHex("")
                                        onSelectPreset(spec.preset)
                                    }
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(Brush.sweepGradient(listOf(spec.primary, spec.secondary, spec.background, spec.primary))),
                                )
                                Text(spec.displayName, fontFamily = ArkFonts.Body, fontSize = 12.sp, color = theme.spec.text)
                                if (picked) {
                                    LiquidBadge("Active", accent = theme.accent)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Accent colour — its own titled card so the heading can never clip.
        item {
            LabCard("Accent colour") {
                Text(
                    "Tints buttons, active dock pill, sliders, switches and glowing borders.",
                    fontFamily = ArkFonts.Body,
                    fontSize = 11.sp,
                    color = theme.spec.subtext,
                )
                ArkThemeCatalog.accentSwatches.chunked(4).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        row.forEach { (hex, color) ->
                            val shown = if (hex.isEmpty()) theme.spec.primary else color
                            val picked = settings.accentOverrideHex == hex
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(shown)
                                    .border(if (picked) 3.dp else 1.dp, if (picked) theme.spec.text else theme.spec.cardStroke, CircleShape)
                                    .arkPressable(label = if (hex.isEmpty()) "Default accent" else "Accent $hex") {
                                        onSelectAccentHex(hex)
                                    },
                            )
                        }
                        if (row.size < 4) {
                            repeat(4 - row.size) { Box(Modifier.size(40.dp)) }
                        }
                    }
                }
            }
        }

        // Live Canvas Engine modes.
        item {
            LabCard("Live Canvas Engine") {
                Text(
                    "Three animated canvases plus a calm Off mode. Switching mode re-skins the entire environment.",
                    fontFamily = ArkFonts.Body,
                    fontSize = 11.sp,
                    color = theme.spec.subtext,
                )
                listOf(
                    Triple(ArkLiveEngine.OFF, "Off", "Calm liquid glass — zero motion, themed in Light and Dark"),
                    Triple(ArkLiveEngine.LIQUID_PRISM, "Liquid Prism Flow", "Iridescent glass ribbons, refractive bokeh, floating dust"),
                    Triple(ArkLiveEngine.CYBER_GRID, "Cyber Grid Scan", "Perspective neon grid, sweeping scan beam, pulsing nodes"),
                    Triple(ArkLiveEngine.CINEMA_AURORA, "Cinema Aurora Wave", "Sweeping cinema spectrum with audio-pulse shimmer"),
                ).forEach { (engine, name, hint) ->
                    val picked = settings.liveEngine == engine
                    // OFF keeps the *current* palette; borrowing a light spec here is what
                    // used to paint a solid white card in Dark mode.
                    val spec = ArkThemeCatalog.forEngine(engine) ?: theme.spec
                    val cardTint = if (engine == ArkLiveEngine.OFF) {
                        theme.spec.glassBase
                    } else {
                        spec.background
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(theme.cardCorner))
                            .background(Brush.horizontalGradient(listOf(cardTint, spec.panelHighest)))
                            .border(
                                width = if (picked) 2.dp else 1.dp,
                                color = if (picked) spec.primary else theme.spec.cardStroke,
                                shape = RoundedCornerShape(theme.cardCorner),
                            )
                            .arkPressable(label = name) { onSelectLiveEngine(engine) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(spec.primary))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = spec.text)
                            Text(hint, fontFamily = ArkFonts.Body, fontSize = 11.sp, color = spec.subtext)
                        }
                        if (picked) {
                            LiquidBadge("ON", accent = spec.primary)
                        }
                    }
                }
            }
        }

        // Engine controls: frame cap + animated borders.
        item {
            LabCard("Engine controls") {
                LiveCanvasControls(
                    liveQuality = settings.liveQuality,
                    onLiveQualityChange = onLiveQualityChange,
                    animatedBorders = settings.animatedBorders,
                    onAnimatedBordersChange = onAnimatedBordersChange,
                )
            }
        }

        // Glass and shape.
        item {
            LabCard("Glass and shape") {
                GlassSlider("Glass intensity", settings.glassIntensity, 0f..1f, onGlassIntensityChange, valueLabel = "${(settings.glassIntensity * 100).toInt()}%")
                GlassSlider("Blur strength", settings.blurStrength, 0f..1f, onBlurStrengthChange, valueLabel = "${(settings.blurStrength * 100).toInt()}%")
                ChipRow("Corners", ArkCornerStyle.entries.toList(), settings.cornerStyle, onCornerStyleChange)
            }
        }

        // Motion and feel.
        item {
            LabCard("Motion and feel") {
                ChipRow("Animation", ArkAnimationLevel.entries.toList(), settings.animationLevel, onAnimationLevelChange)
                ChipRow("Haptics", ArkHapticStrength.entries.toList(), settings.hapticStrength, onHapticStrengthChange)
                LiquidToggleRow("Reduce transparency", "Swap frosted glass for crisp tinted panels", settings.reduceTransparency, onReduceTransparencyChange)
                LiquidToggleRow("UI sounds", "Soft click on glass controls", settings.uiSoundsEnabled, onUiSoundsChange)
            }
        }
    }
}

@Composable
private fun LabCard(title: String, content: @Composable () -> Unit) {
    val theme = LocalArkTheme.current
    LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.spec.text)
            content()
        }
    }
}

@Composable
private fun <T : Enum<T>> ChipRow(label: String, options: List<T>, selected: T, onSelect: (T) -> Unit) {
    val theme = LocalArkTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontFamily = ArkFonts.Body, fontSize = 13.sp, color = theme.spec.text)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            options.forEach { option ->
                GlassChip(
                    label = option.name.lowercase().replaceFirstChar { it.uppercase() },
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Kept for callers that still want the plain glass surface helper in this package. */
@Composable
internal fun LabGlassSurface(content: @Composable () -> Unit) {
    GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) { content() }
}

/** Unused-colour guard: keeps the accent swatch palette referenced for previews. */
internal val LabAccentPreview: Color = Color(0xFF8B6BFF)