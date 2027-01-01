package com.ruakstudio.arkeditor.ui.themelab

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.engine.AppSettings
import com.ruakstudio.arkeditor.engine.ArkAnimationLevel
import com.ruakstudio.arkeditor.engine.ArkCornerStyle
import com.ruakstudio.arkeditor.engine.ArkHapticStrength
import com.ruakstudio.arkeditor.engine.ArkThemePreset
import com.ruakstudio.arkeditor.ui.glass.GlassChip
import com.ruakstudio.arkeditor.ui.glass.GlassSlider
import com.ruakstudio.arkeditor.ui.glass.GlassSurface
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.ArkThemeCatalog
import com.ruakstudio.arkeditor.ui.theme.ArkThemeSpec
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
) {
    val theme = LocalArkTheme.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Theme Lab",
                    fontFamily = ArkFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = theme.spec.text,
                )
                Text(
                    text = "Tap any live theme to reshape colors, glass edges, corners, icons, and motion across the whole app.",
                    fontFamily = ArkFonts.Body,
                    fontSize = 13.sp,
                    color = theme.spec.subtext,
                )
            }
        }

        items(ArkThemeCatalog.all, key = { it.preset.name }) { spec ->
            LiveThemePreviewCard(
                spec = spec,
                selected = spec.preset == settings.themePreset,
                animate = theme.ambientMotionEnabled,
                onClick = { onSelectPreset(spec.preset) },
            )
        }

        item {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Liquid Glass Controls",
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = theme.spec.text,
                    )

                    Text(
                        text = "Accent Color",
                        fontFamily = ArkFonts.Body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = theme.spec.text,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ArkThemeCatalog.accentSwatches.forEach { (hex, color) ->
                            val active = settings.accentOverrideHex.equals(hex, ignoreCase = true)
                            val swatchColor = if (hex.isEmpty()) theme.spec.primary else color
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (active) 3.dp else 1.dp,
                                        color = if (active) Color.White else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape,
                                    )
                                    .arkPressable(label = if (hex.isEmpty()) "Theme default accent" else "Accent $hex") {
                                        onSelectAccentHex(hex)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF060A14),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    GlassSlider(
                        label = "Glass Intensity",
                        value = settings.glassIntensity,
                        valueRange = 0f..1f,
                        valueLabel = "${(settings.glassIntensity * 100).toInt()}%",
                        onValueChange = onGlassIntensityChange,
                    )

                    GlassSlider(
                        label = "Blur Strength",
                        value = settings.blurStrength,
                        valueRange = 0f..1f,
                        valueLabel = "${(settings.blurStrength * 100).toInt()}%",
                        onValueChange = onBlurStrengthChange,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Corner Style",
                            fontFamily = ArkFonts.Body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = theme.spec.text,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ArkCornerStyle.entries.forEach { style ->
                                GlassChip(
                                    label = style.name.lowercase().replaceFirstChar { it.uppercase() },
                                    selected = settings.cornerStyle == style,
                                    onClick = { onCornerStyleChange(style) },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Animation Level",
                            fontFamily = ArkFonts.Body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = theme.spec.text,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ArkAnimationLevel.entries.forEach { level ->
                                GlassChip(
                                    label = level.name.lowercase().replaceFirstChar { it.uppercase() },
                                    selected = settings.animationLevel == level,
                                    onClick = { onAnimationLevelChange(level) },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Haptic Strength",
                            fontFamily = ArkFonts.Body,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = theme.spec.text,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ArkHapticStrength.entries.forEach { strength ->
                                GlassChip(
                                    label = strength.name.lowercase().replaceFirstChar { it.uppercase() },
                                    selected = settings.hapticStrength == strength,
                                    onClick = { onHapticStrengthChange(strength) },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduce transparency", fontFamily = ArkFonts.Body, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = theme.spec.text)
                            Text("Disable blur and boost panel opacity", fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtext)
                        }
                        Switch(
                            checked = settings.reduceTransparency,
                            onCheckedChange = onReduceTransparencyChange,
                            colors = SwitchDefaults.colors(checkedTrackColor = theme.accent),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("UI sounds", fontFamily = ArkFonts.Body, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = theme.spec.text)
                            Text("Subtle click feedback (off by default)", fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtext)
                        }
                        Switch(
                            checked = settings.uiSoundsEnabled,
                            onCheckedChange = onUiSoundsChange,
                            colors = SwitchDefaults.colors(checkedTrackColor = theme.accent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveThemePreviewCard(
    spec: ArkThemeSpec,
    selected: Boolean,
    animate: Boolean,
    onClick: () -> Unit,
) {
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "preview_${spec.preset}")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8_000 + spec.motionDurationMs * 12, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase_${spec.preset}",
        )
        value
    } else {
        0.9f
    }
    val shape = RoundedCornerShape(spec.baseCornerDp + 2.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) spec.primary else spec.cardStrokeStrong,
                shape = shape,
            )
            .arkPressable(label = "Apply ${spec.displayName} theme", onClick = onClick),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Brush.linearGradient(listOf(spec.background, spec.backgroundDeep)))
            drawCircle(
                Brush.radialGradient(
                    listOf(spec.auroraA.copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(size.width * (0.2f + 0.12f * cos(phase)), size.height * 0.3f),
                    radius = size.width * 0.52f,
                ),
                radius = size.width * 0.52f,
                center = Offset(size.width * (0.2f + 0.12f * cos(phase)), size.height * 0.3f),
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(spec.auroraB.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * (0.82f - 0.10f * sin(phase)), size.height * 0.68f),
                    radius = size.width * 0.45f,
                ),
                radius = size.width * 0.45f,
                center = Offset(size.width * (0.82f - 0.10f * sin(phase)), size.height * 0.68f),
            )
            // Mini animated timeline & floating glass dock preview inside the card
            val dockW = size.width * 0.56f
            val dockX = size.width * 0.40f
            drawRoundRect(
                color = spec.glassBase.copy(alpha = 0.72f),
                topLeft = Offset(dockX, size.height * 0.62f),
                size = Size(dockW, 34f),
                cornerRadius = CornerRadius(spec.baseCornerDp.value, spec.baseCornerDp.value),
            )
            for (i in 0..3) {
                val bx = dockX + 18f + i * (dockW - 36f) / 3.4f
                drawRoundRect(
                    color = if (i == 1) spec.primary else spec.secondary.copy(alpha = 0.5f),
                    topLeft = Offset(bx, size.height * 0.67f),
                    size = Size(28f, 16f),
                    cornerRadius = CornerRadius(6f, 6f),
                )
            }
            if (spec.filmStripAccent) {
                var x = 20f
                while (x < size.width - 20f) {
                    drawRoundRect(
                        color = spec.primary.copy(alpha = 0.28f),
                        topLeft = Offset(x, 12f),
                        size = Size(16f, 6f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                    x += 34f
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = spec.displayName,
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = spec.text,
                    )
                    Text(
                        text = spec.tagline,
                        fontFamily = ArkFonts.Body,
                        fontSize = 12.sp,
                        color = spec.subtextStrong,
                    )
                }
                if (selected) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(spec.primary)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = spec.onPrimary, modifier = Modifier.size(14.dp))
                        Text("Active", fontFamily = ArkFonts.Body, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = spec.onPrimary)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(spec.primary, spec.secondary, spec.tertiary).forEach { c ->
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(c))
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${spec.iconStyle.name.lowercase().replaceFirstChar { it.uppercase() }} • ${spec.motionDurationMs}ms motion",
                    fontFamily = ArkFonts.Body,
                    fontSize = 11.sp,
                    color = spec.subtextStrong,
                )
            }
        }
    }
}
