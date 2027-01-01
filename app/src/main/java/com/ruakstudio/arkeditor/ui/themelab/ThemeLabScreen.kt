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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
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
import com.ruakstudio.arkeditor.engine.ArkAnimationLevel
import com.ruakstudio.arkeditor.engine.ArkCornerStyle
import com.ruakstudio.arkeditor.engine.ArkHapticStrength
import com.ruakstudio.arkeditor.engine.ArkLiveEngine
import com.ruakstudio.arkeditor.engine.ArkThemePreset
import com.ruakstudio.arkeditor.ui.glass.GlassChip
import com.ruakstudio.arkeditor.ui.glass.GlassSlider
import com.ruakstudio.arkeditor.ui.glass.GlassSurface
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.ArkThemeCatalog
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme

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
) {
    val theme = LocalArkTheme.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Themes", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = theme.spec.text) }

        item {
            ThemeCard("Colour palettes") {
                ArkThemeCatalog.all.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { spec ->
                            val picked = settings.liveEngine == ArkLiveEngine.OFF && settings.themePreset == spec.preset
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(if (picked) 2.dp else 1.dp, if (picked) theme.accent else theme.spec.cardStroke, RoundedCornerShape(18.dp))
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
                                    Modifier.size(54.dp).clip(CircleShape)
                                        .background(Brush.sweepGradient(listOf(spec.primary, spec.secondary, spec.background, spec.primary))),
                                )
                                Text(spec.displayName, fontFamily = ArkFonts.Body, fontSize = 12.sp, color = theme.spec.text)
                            }
                        }
                    }
                }
                Text("Accent colour", fontFamily = ArkFonts.Body, fontSize = 13.sp, color = theme.spec.text)
                ArkThemeCatalog.accentSwatches.chunked(7).forEach { row ->
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        row.forEach { (hex, color) ->
                            val shown = if (hex.isEmpty()) theme.spec.primary else color
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(shown)
                                    .border(if (settings.accentOverrideHex == hex) 3.dp else 0.dp, theme.spec.text, CircleShape)
                                    .arkPressable(label = if (hex.isEmpty()) "Default accent" else "Accent $hex") { onSelectAccentHex(hex) },
                            )
                        }
                    }
                }
            }
        }

        item {
            ThemeCard("Live engine") {
                listOf(
                    Triple(ArkLiveEngine.OFF, "Off", "Calm liquid glass"),
                    Triple(ArkLiveEngine.EDIT_BAY, "Edit Bay", "Moving timeline, waveform and playhead"),
                    Triple(ArkLiveEngine.LENS, "Cine Lens", "Aperture, focus brackets, REC and levels"),
                    Triple(ArkLiveEngine.SCOPE, "Color Scope", "RGB waveform, vectorscope and film strip"),
                ).forEach { (engine, name, hint) ->
                    val picked = settings.liveEngine == engine
                    val spec = ArkThemeCatalog.forEngine(engine) ?: ArkThemeCatalog.LiquidLight
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(theme.cardCorner))
                            .background(Brush.horizontalGradient(listOf(spec.background, spec.panelHighest)))
                            .border(if (picked) 2.dp else 1.dp, if (picked) spec.primary else theme.spec.cardStroke, RoundedCornerShape(theme.cardCorner))
                            .arkPressable(label = name) { onSelectLiveEngine(engine) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(spec.primary))
                        Column(Modifier.weight(1f)) {
                            Text(name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = spec.text)
                            Text(hint, fontFamily = ArkFonts.Body, fontSize = 11.sp, color = spec.subtext)
                        }
                        if (picked) Text("ON", fontFamily = ArkFonts.Display, fontSize = 12.sp, color = spec.primary)
                    }
                }
            }
        }

        item {
            ThemeCard("Glass and shape") {
                GlassSlider("Glass intensity", settings.glassIntensity, 0f..1f, onGlassIntensityChange, valueLabel = "${(settings.glassIntensity * 100).toInt()}%")
                GlassSlider("Blur strength", settings.blurStrength, 0f..1f, onBlurStrengthChange, valueLabel = "${(settings.blurStrength * 100).toInt()}%")
                ChipRow("Corners", ArkCornerStyle.entries, settings.cornerStyle, onCornerStyleChange)
            }
        }

        item {
            ThemeCard("Motion and feel") {
                ChipRow("Animation", ArkAnimationLevel.entries, settings.animationLevel, onAnimationLevelChange)
                ChipRow("Haptics", ArkHapticStrength.entries, settings.hapticStrength, onHapticStrengthChange)
                SwitchRow("Reduce transparency", settings.reduceTransparency, onReduceTransparencyChange)
                SwitchRow("UI sounds", settings.uiSoundsEnabled, onUiSoundsChange)
            }
        }
    }
}

@Composable
private fun ThemeCard(title: String, content: @Composable () -> Unit) {
    val theme = LocalArkTheme.current
    GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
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

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val theme = LocalArkTheme.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontFamily = ArkFonts.Body, fontSize = 13.sp, color = theme.spec.text)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
