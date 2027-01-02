package com.ruakstudio.arkeditor.ui.editor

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.model.Clip
import com.ruakstudio.arkeditor.model.EffectCategory
import com.ruakstudio.arkeditor.model.EffectType
import com.ruakstudio.arkeditor.model.TrackedObject
import com.ruakstudio.arkeditor.ui.glass.GlassSlider
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.ClearCutAccents
import com.ruakstudio.arkeditor.ui.theme.LocalClearCutColors
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Visual family used to pick a live preview glyph for an effect tile. */
private enum class GlyphFamily {
    SOFT_BLUR,
    RADIAL_BLUR,
    MOTION_BLUR,
    PIXEL,
    SUN,
    CONTRAST,
    SPECTRUM,
    RGB_SPLIT,
    RIPPLE,
    MIRROR,
    GRAIN,
    FLARE,
    TONE,
    PARTICLES,
    PRISM,
}

private fun EffectType.glyphFamily(): GlyphFamily = when (this) {
    EffectType.GAUSSIAN_BLUR, EffectType.DREAMY_GLOW, EffectType.BLOOM, EffectType.FOG -> GlyphFamily.SOFT_BLUR
    EffectType.RADIAL_BLUR, EffectType.BOKEH, EffectType.TILT_SHIFT -> GlyphFamily.RADIAL_BLUR
    EffectType.MOTION_BLUR, EffectType.WHIP_BLUR, EffectType.SPIN_BLUR, EffectType.ZOOM_PULSE,
    EffectType.BEAT_ZOOM, EffectType.ECHO_TRAIL, EffectType.AFTERIMAGE, EffectType.CAMERA_SHAKE -> GlyphFamily.MOTION_BLUR
    EffectType.MOSAIC, EffectType.TRACKED_MOSAIC, EffectType.PIXELATE, EffectType.PIXEL_ART,
    EffectType.HALFTONE, EffectType.POSTERIZE, EffectType.BLOCK_SHIFT, EffectType.NINE_SPLIT,
    EffectType.FOUR_SPLIT -> GlyphFamily.PIXEL
    EffectType.BRIGHTNESS, EffectType.EXPOSURE, EffectType.HIGHLIGHTS, EffectType.WHITES,
    EffectType.FADE, EffectType.RETOUCH, EffectType.SPOTLIGHT -> GlyphFamily.SUN
    EffectType.CONTRAST, EffectType.GAMMA, EffectType.SHADOWS, EffectType.BLACKS -> GlyphFamily.CONTRAST
    EffectType.SATURATION, EffectType.VIBRANCE, EffectType.TEMPERATURE, EffectType.TINT,
    EffectType.DUOTONE, EffectType.THERMAL -> GlyphFamily.SPECTRUM
    EffectType.RGB_SPLIT, EffectType.CHROMATIC_ABERRATION, EffectType.DIGITAL_TEAR, EffectType.SIGNAL_LOSS,
    EffectType.SCANLINE_JITTER, EffectType.GLITCH, EffectType.HOLOGRAM, EffectType.VHS_REWIND,
    EffectType.VHS_RETRO, EffectType.CRT_SCREEN -> GlyphFamily.RGB_SPLIT
    EffectType.WAVE, EffectType.GLASS_RIPPLE, EffectType.SWIRL, EffectType.BULGE, EffectType.FISHEYE,
    EffectType.TINY_PLANET, EffectType.KALEIDOSCOPE -> GlyphFamily.RIPPLE
    EffectType.MIRROR, EffectType.MIRROR_QUAD -> GlyphFamily.MIRROR
    EffectType.FILM_GRAIN, EffectType.OLD_FILM_SCRATCHES, EffectType.DUST_AND_HAIR, EffectType.SUPER_8,
    EffectType.FLICKER_8MM, EffectType.CAMCORDER_90S, EffectType.POLAROID, EffectType.VINTAGE -> GlyphFamily.GRAIN
    EffectType.LIGHT_LEAK, EffectType.RAINBOW_LEAK, EffectType.ANAMORPHIC_FLARE, EffectType.GOD_RAYS,
    EffectType.STROBE_FLASH, EffectType.NEON_EDGES, EffectType.PRISM -> GlyphFamily.FLARE
    EffectType.GRAYSCALE, EffectType.SEPIA, EffectType.INVERT, EffectType.NOIR, EffectType.COOL_TONE,
    EffectType.WARM_TONE, EffectType.CYBERPUNK, EffectType.NIGHT_VISION, EffectType.COMIC, EffectType.SKETCH,
    EffectType.OIL_PAINT -> GlyphFamily.TONE
    EffectType.SNOW, EffectType.RAIN, EffectType.CONFETTI, EffectType.HEARTS, EffectType.SPARKLES -> GlyphFamily.PARTICLES
    else -> GlyphFamily.PRISM
}

/** Category tabs for the effects grid. */
private enum class EffectTab(val label: String, val categories: Set<EffectCategory>) {
    ALL("All", EffectCategory.entries.toSet()),
    BLUR("Blur & Intro", setOf(EffectCategory.BLUR, EffectCategory.LENS, EffectCategory.ATMOSPHERE)),
    COLOR("Color", setOf(EffectCategory.COLOR)),
    FILTERS("Filters", setOf(EffectCategory.FILTER, EffectCategory.RETRO, EffectCategory.ART)),
    GLITCH("Glitch & Distortion", setOf(EffectCategory.GLITCH, EffectCategory.DISTORTION, EffectCategory.MOTION)),
    GLOW("Glow & Cinema", setOf(EffectCategory.LIGHT, EffectCategory.KEYING, EffectCategory.SPEED)),
}

/**
 * Next-gen Effects & Filters sheet.
 *
 * Spacious square liquid-glass tiles (two per row), each with its own live animated
 * preview glyph that demonstrates the effect, an applied checkmark + glowing border,
 * and a glass intensity slider above the grid. Replaces the old cramped horizontal
 * strip of text cards that all shared one generic palette icon.
 */
@Composable
fun NextGenEffectsPanel(
    selectedClip: Clip?,
    trackedObjects: List<TrackedObject> = emptyList(),
    onAddEffect: (EffectType) -> Unit,
    onAddTrackedMosaic: (TrackedObject) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalClearCutColors.current
    val theme = LocalArkTheme.current
    var selectedTab by remember { mutableStateOf(EffectTab.ALL) }
    var previewIntensity by remember { mutableStateOf(0.65f) }
    val accent = theme.accent

    val effects = remember(selectedTab) {
        genericAddableEffectTypes.filter { it.category in selectedTab.categories }
    }
    val clipTrackedObjects = remember(selectedClip?.id, trackedObjects) {
        selectedClip?.let { clip ->
            trackedObjects.filter { it.sourceClipId == clip.id && it.isEnabled && it.keyframes.isNotEmpty() }
        } ?: emptyList()
    }

    PremiumEditorPanel(
        title = stringResource(R.string.tool_effects),
        subtitle = stringResource(R.string.panel_effects_subtitle),
        icon = Icons.Default.AutoFixHigh,
        accent = accent,
        onClose = onClose,
        scrollable = true,
        modifier = modifier.heightIn(max = 560.dp),
    ) {
        // Intensity slider sits directly above the grid.
        GlassSlider(
            label = "Preview intensity",
            value = previewIntensity,
            valueRange = 0f..1f,
            onValueChange = { previewIntensity = it },
            valueLabel = "${(previewIntensity * 100).toInt()}%",
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EffectTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label, style = androidx.compose.material3.MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colors.panel,
                        labelColor = colors.subtext,
                        selectedContainerColor = accent.copy(alpha = 0.18f),
                        selectedLabelColor = accent,
                    ),
                )
            }
        }

        if (clipTrackedObjects.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.GpsFixed, null, tint = ClearCutAccents.Sky, modifier = Modifier.size(16.dp))
                clipTrackedObjects.forEach { trackedObject ->
                    val isApplied = selectedClip?.effects?.any {
                        it.type == EffectType.TRACKED_MOSAIC && it.targetTrackedObjectId == trackedObject.id
                    } == true
                    FilterChip(
                        selected = isApplied,
                        onClick = { if (!isApplied) onAddTrackedMosaic(trackedObject) },
                        label = { Text(trackedObject.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.panel,
                            labelColor = colors.subtext,
                            selectedContainerColor = ClearCutAccents.Sky.copy(alpha = 0.18f),
                            selectedLabelColor = ClearCutAccents.Sky,
                        ),
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            items(effects, key = { it.name }) { effectType ->
                val isApplied = selectedClip?.effects?.any { it.type == effectType } == true
                EffectTile(
                    effectType = effectType,
                    applied = isApplied,
                    accent = accent,
                    intensity = previewIntensity,
                    onClick = { onAddEffect(effectType) },
                )
            }
        }
    }
}

@Composable
private fun EffectTile(
    effectType: EffectType,
    applied: Boolean,
    accent: Color,
    intensity: Float,
    onClick: () -> Unit,
) {
    val colors = LocalClearCutColors.current
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        if (applied) accent.copy(alpha = 0.22f) else colors.panelRaised,
                        if (applied) accent.copy(alpha = 0.08f) else colors.panel,
                    ),
                ),
            )
            .border(
                width = if (applied) 2.dp else 1.dp,
                color = if (applied) accent else colors.cardStroke,
                shape = shape,
            )
            .arkPressable(label = "Apply ${effectType.displayName}", onClick = onClick)
            .padding(10.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.panelHighest.copy(alpha = 0.7f)),
            ) {
                EffectGlyph(
                    effectType = effectType,
                    accent = accent,
                    secondary = colors.accentSecondary,
                    intensity = intensity,
                    modifier = Modifier.matchParentSize(),
                )
                if (applied) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Check, null, tint = colors.canvas, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Text(
                text = effectType.displayName,
                fontFamily = ArkFonts.Body,
                fontWeight = if (applied) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 12.sp,
                color = if (applied) accent else colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Live animated preview glyph: one distinct visual per effect family. */
@Composable
private fun EffectGlyph(
    effectType: EffectType,
    accent: Color,
    secondary: Color,
    intensity: Float,
    modifier: Modifier = Modifier,
) {
    val theme = LocalArkTheme.current
    val family = remember(effectType) { effectType.glyphFamily() }
    val phase = if (theme.ambientMotionEnabled) {
        val transition = rememberInfiniteTransition(label = "effect_glyph_${effectType.name}")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2_200, easing = LinearEasing), RepeatMode.Reverse),
            label = "effect_glyph_phase_${effectType.name}",
        )
        value
    } else {
        0.5f
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val power = intensity.coerceIn(0.05f, 1f)
        when (family) {
            GlyphFamily.SOFT_BLUR -> softBlur(w, h, accent, phase, power)
            GlyphFamily.RADIAL_BLUR -> radialBlur(w, h, accent, phase, power)
            GlyphFamily.MOTION_BLUR -> motionBlur(w, h, accent, secondary, phase, power)
            GlyphFamily.PIXEL -> pixelGrid(w, h, accent, secondary, phase, power)
            GlyphFamily.SUN -> sunBeam(w, h, accent, phase, power)
            GlyphFamily.CONTRAST -> contrastOrb(w, h, accent, phase, power)
            GlyphFamily.SPECTRUM -> spectrumWave(w, h, accent, secondary, phase, power)
            GlyphFamily.RGB_SPLIT -> rgbSplit(w, h, accent, secondary, phase, power)
            GlyphFamily.RIPPLE -> ripple(w, h, accent, secondary, phase, power)
            GlyphFamily.MIRROR -> mirrorGlyph(w, h, accent, phase, power)
            GlyphFamily.GRAIN -> grain(w, h, accent, phase, power)
            GlyphFamily.FLARE -> flare(w, h, accent, secondary, phase, power)
            GlyphFamily.TONE -> toneSplit(w, h, accent, secondary, phase, power)
            GlyphFamily.PARTICLES -> particles(w, h, accent, secondary, phase, power)
            GlyphFamily.PRISM -> prismGlyph(w, h, accent, secondary, phase, power)
        }
    }
}

private fun DrawScope.softBlur(w: Float, h: Float, accent: Color, phase: Float, power: Float) {
    for (ring in 1..5) {
        val radius = w * (0.10f + 0.07f * ring) * (0.7f + 0.5f * phase * power)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.42f * power), Color.Transparent),
                center = Offset(w / 2f, h / 2f),
                radius = radius,
            ),
            radius = radius,
            center = Offset(w / 2f, h / 2f),
        )
    }
    drawCircle(Color.White.copy(alpha = 0.55f * power), w * 0.06f, Offset(w / 2f, h / 2f))
}

private fun DrawScope.radialBlur(w: Float, h: Float, accent: Color, phase: Float, power: Float) {
    val c = Offset(w / 2f, h / 2f)
    for (i in 0 until 18) {
        val a = i * (Math.PI.toFloat() / 9f)
        val inner = w * (0.10f + 0.05f * phase)
        val outer = w * (0.34f + 0.14f * power)
        drawLine(
            color = accent.copy(alpha = 0.30f + 0.35f * power),
            start = c + Offset(cos(a), sin(a)) * inner,
            end = c + Offset(cos(a), sin(a)) * outer,
            strokeWidth = 2.4f.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
    drawCircle(Color.White.copy(alpha = 0.7f), w * 0.05f, c)
}

private fun DrawScope.motionBlur(w: Float, h: Float, accent: Color, secondary: Color, phase: Float, power: Float) {
    for (i in 0 until 7) {
        val y = h * (0.14f + i * 0.12f)
        val shift = (phase * 2f - 1f) * w * 0.22f * power
        drawLine(
            brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.75f), secondary.copy(alpha = 0.15f))),
            start = Offset(w * 0.08f + shift, y),
            end = Offset(w * 0.92f + shift, y),
            strokeWidth = 3f.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

private fun DrawScope.pixelGrid(w: Float, h: Float, accent: Color, secondary: Color, phase: Float, power: Float) {
    val cells = 6
    val cell = w / cells
    val blockSize = cell * (1f - 0.55f * power * (0.4f + 0.6f * phase))
    for (row in 0 until cells) {
        for (col in 0 until cells) {
            val seed = (row * cells + col) * 0.41f
            val visible = abs(sin(seed + phase * 3f)) > 0.25f
            if (!visible) continue
            val color = if ((row + col) % 3 == 0) secondary else accent
            drawRect(
                color = color.copy(alpha = 0.30f + 0.5f * power),
                topLeft = Offset(col * cell + (cell - blockSize) / 2f, row * cell + (cell - blockSize) / 2f),
                size = Size(blockSize, blockSize),
            )
        }
    }
}

private fun DrawScope.sunBeam(w: Float, h: Float, accent: Color, phase: Float, power: Float) {
    val sun = Offset(w * 0.5f, h * (0.55f - 0.12f * phase))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE2A8).copy(alpha = 0.95f), Color(0xFFFF9A4D).copy(alpha = 0.45f * power), Color.Transparent),
            center = sun,
            radius = w * 0.44f,
        ),
        radius = w * 0.44f,
        center = sun,
    )
    for (ray in 0 until 8) {
        val a = ray * (Math.PI.toFloat() / 4f) + phase * 0.8f
        drawLine(
            color = Color(0xFFFFD08A).copy(alpha = 0.30f + 0.4f * power),
            start = sun + Offset(cos(a), sin(a)) * w * 0.12f,
            end = sun + Offset(cos(a), sin(a)) * w * 0.42f,
            strokeWidth = 2f.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

private fun DrawScope.contrastOrb(w: Float, h: Float, accent: Color, phase: Float, power: Float) {
    val c = Offset(w / 2f, h / 2f)
    val r = w * 0.26f
    drawCircle(Color(0xFF0B0B12), r, c)
    drawArc(
        color = Color.White.copy(alpha = 0.85f),
        startAngle = -90f + 40f * phase,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 2f),
    )
    drawCircle(accent.copy(alpha = 0.35f + 0.4f * power), r * 1.25f, c, style = Stroke(2f.dp.toPx()))
}

private fun DrawScope.spectrumWave(w: Float, h: Float, accent: Color, secondary: Color, phase: Float, power: Float) {
    val colors = listOf(Color(0xFFFF5F8F), Color(0xFFFFB86B), Color(0xFF7CFFCB), Color(0xFF3FE0FF), Color(0xFF8B6BFF))
    for (layer in 0 until 3) {
        val path = androidx.compose.ui.graphics.Path()
        val baseY = h * (0.38f + 0.14f * layer)
        val amp = h * 0.16f * power
        path.moveTo(0f, baseY)
        val steps = 28
        for (i in 0..steps) {
            val f = i / steps.toFloat()
            val y = baseY + sin(f * 9f + phase * 5f + layer * 1.4f) * amp
            path.lineTo(f * w, y)
        }
        drawPath(
            path = path,
            color = if (layer == 1) secondary else colors[layer % colors.size].copy(alpha = 0.85f),
            style = Stroke(width = 2.6f.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
    }
    drawCircle(accent.copy(alpha = 0.5f), w * 0.05f, Offset(w * (0.2f + 0.6f * phase), h * 0.5f))
}

private fun DrawScope.rgbSplit(w: Float, h: Float, accent: Color, secondary: Color, phase: Float, power: Float) {
    val offset = w * 0.10f * power * (0.4f + 0.6f * phase)
    val channels = listOf(Color(0xFFFF2D55), Color(0xFF2DFF88), Color(0xFF2D8CFF))
    channels.forEachIndexed { index, color ->
        val shift = offset * (index - 1)
        drawRect(
            color = color.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.18f + shift, h * (0.22f + index * 0.16f)),
            size = Size(w * 0.64f, h * 0.12f),
        )
    }
    for (i in 0 until 4) {
        val y = h * (0.12f + i * 0.22f)
        drawRect(secondary.copy(alpha = 0.35f), Offset(0f, y), Size(w, h * 0.03f))
    }
    drawCircle(Color.White.copy(alpha = 0.6f), w * 0.04f, Offset(w * 0.5f, h * 0.5f))
}

private fun DrawScope.ripple(w: Float, h: Float, accent: Color, secondary: Color, phase: Float, power: Float) {
    val c = Offset(w / 2f, h / 2f)
    for (ring in 1..4) {
        val r = w * (0.08f * ring) * (0.6f + 0.7f * phase * power)
        drawCircle(
            color = if (ring % 2 == 0) secondary else accent,
            radius = r,
            center = c,
            style = Stroke(width = 2f.dp.toPx()),
            alpha = 0.75f - ring * 0.12f,
        )
    }
    drawCircle(Color.White.copy(alpha = 0.7f), w * 0.05f, c)
}

private fun DrawScope.mirrorGlyph(w: Float, h: Float, accent: Color, phase: Float, power: Float) {
    val half = w / 2f
    drawRect(accent.copy(alpha = 0.35f + 0.35f * power), Offset(0f, h * 0.2f), Size(half - 2f, h * 0.6f))
    drawRect(accent.copy(alpha = 0.18f + 0.25f * power), Offset(half + 2f, h * 0.2f), Size(half - 2f, h * 0.6f))
    drawLine(Color.White.copy(alpha = 0.8f), Offset(half, h * 0.1f), Offset(half, h * 0.9f), 2f.dp.toPx())
    val dot = Offset(half - w * 0.18f * (0.5f + 0.5f * phase), h * 0.5f)
    drawCircle(Color.White.copy(alpha = 0.85f), w * 0.05f, dot)
    drawCircle(Color.White.copy(alpha = 0.45f), w * 0.05f, Offset(w - dot.x, dot.y))
}

private fun DrawScope.grain(w: Float, h: Float, accent: Color, phase: Float, power: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A2118), Color(0xFF0E0A06))))
    for (i in 0 until 70) {
        val seed = i * 1.31f
        val x = w * ((seed * 0.29f + phase * 0.25f) % 1f)
        val y = h * ((seed * 0.53f) % 1f)
        drawCircle(Color.White.copy(alpha = (0.08f + 0.22f * power) * abs(sin(seed + phase * 6f))), 1.1f.dp.toPx(), Offset(x, y))
    }
    drawLine(accent.copy(alpha = 0.35f), Offset(0f, h * 0.5f), Offset(w, h * 0.42f), 1.4f.dp.toPx())
}

private fun DrawScope.flare(w: Float, h: Float, accent: Color, secondary: Color, phase: Float, power: Float) {
    val center = Offset(w * (0.25f + 0.5f * phase), h * 0.5f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.9f), accent.copy(alpha = 0.55f * power), secondary.copy(alpha = 0.20f), Color.Transparent),
            center = center,
            radius = w * 0.46f,
        ),
        radius = w * 0.46f,
        center = center,
    )
    drawLine(Color.White.copy(alpha = 0.75f), Offset(w * 0.06f, center.y), Offset(w * 0.94f, center.y), 1.6f.dp.toPx())
    drawLine(Color.White.copy(alpha = 0.45f), Offset(center.x, h * 0.08f), Offset(center.x, h * 0.92f), 1.2f.dp.toPx())
}

private fun DrawScope.toneSplit(w: Float, h: Float, accent: Color, secondary: Color, phase: Float, power: Float) {
    drawRect(Brush.horizontalGradient(listOf(Color(0xFF12233F), Color(0xFF3A2A18))))
    drawRect(secondary.copy(alpha = 0.30f * power), Offset(0f, 0f), Size(w * (0.25f + 0.5f * phase), h))
    drawRect(accent.copy(alpha = 0.25f * power), Offset(w * 0.5f, 0f), Size(w * 0.5f, h))
    drawLine(Color.White.copy(alpha = 0.5f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 1.4f.dp.toPx())
}

private fun DrawScope.particles(w: Float, h: Float, accent: Color, secondary: Color, phase: Float, power: Float) {
    for (i in 0 until 26) {
        val seed = i * 0.77f
        val x = w * ((seed * 0.41f + phase * 0.3f) % 1f)
        val y = h * ((seed * 0.67f + phase * 0.5f) % 1f)
        val color = if (i % 3 == 0) secondary else accent
        val r = (1.4f + (i % 3) * 0.9f).dp.toPx()
        drawCircle(color.copy(alpha = 0.35f + 0.5f * power), r, Offset(x, y))
    }
}

private fun DrawScope.prismGlyph(w: Float, h: Float, accent: Color, secondary: Color, phase: Float, power: Float) {
    drawRect(Brush.linearGradient(listOf(Color(0xFF0B0A24), Color(0xFF1B1140))))
    val sweep = w * (-0.3f + 1.6f * phase)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, accent.copy(alpha = 0.75f * power), secondary.copy(alpha = 0.65f * power), Color.Transparent),
            startX = sweep - w * 0.22f,
            endX = sweep + w * 0.22f,
        ),
    )
    drawCircle(Color.White.copy(alpha = 0.75f), w * 0.05f, Offset(sweep, h * 0.5f))
}

/** Unused-corner guard kept for tile shape tuning. */
internal fun effectTileRadius(size: Size): CornerRadius = CornerRadius(size.minDimension / 2f)