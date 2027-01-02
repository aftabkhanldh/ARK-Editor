package com.ruakstudio.arkeditor.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ruakstudio.arkeditor.model.Clip
import com.ruakstudio.arkeditor.model.Effect
import com.ruakstudio.arkeditor.model.EffectType
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Overlay families used by the live preview effect layer. */
private enum class OverlayKind {
    WASH,
    VIGNETTE,
    HAZE,
    STREAKS,
    GRID,
    GLITCH,
    LIGHT,
    PARTICLES,
    RIPPLE,
    NONE,
}

private fun EffectType.overlayKind(): OverlayKind = when (this) {
    // Colour / tone -> a translucent wash that never hides the picture.
    EffectType.BRIGHTNESS, EffectType.EXPOSURE, EffectType.HIGHLIGHTS, EffectType.WHITES,
    EffectType.RETOUCH, EffectType.FADE, EffectType.GAMMA -> OverlayKind.WASH
    EffectType.CONTRAST, EffectType.SHADOWS, EffectType.BLACKS, EffectType.NOIR -> OverlayKind.VIGNETTE
    EffectType.SATURATION, EffectType.VIBRANCE, EffectType.TEMPERATURE, EffectType.TINT,
    EffectType.GRAYSCALE, EffectType.SEPIA, EffectType.INVERT, EffectType.COOL_TONE,
    EffectType.WARM_TONE, EffectType.CYBERPUNK, EffectType.VINTAGE, EffectType.DUOTONE,
    EffectType.THERMAL, EffectType.NIGHT_VISION, EffectType.COMIC, EffectType.SKETCH,
    EffectType.OIL_PAINT, EffectType.POSTERIZE -> OverlayKind.WASH

    // Blur / atmosphere -> soft haze or directional streaks.
    EffectType.GAUSSIAN_BLUR, EffectType.DREAMY_GLOW, EffectType.BLOOM, EffectType.FOG -> OverlayKind.HAZE
    EffectType.RADIAL_BLUR, EffectType.BOKEH, EffectType.TILT_SHIFT, EffectType.MOTION_BLUR,
    EffectType.WHIP_BLUR, EffectType.SPIN_BLUR, EffectType.ZOOM_PULSE, EffectType.BEAT_ZOOM,
    EffectType.ECHO_TRAIL, EffectType.AFTERIMAGE, EffectType.CAMERA_SHAKE, EffectType.BOUNCE -> OverlayKind.STREAKS

    // Pixel / mosaic / split -> a faint block grid.
    EffectType.MOSAIC, EffectType.TRACKED_MOSAIC, EffectType.PIXELATE, EffectType.PIXEL_ART,
    EffectType.HALFTONE, EffectType.BLOCK_SHIFT, EffectType.FOUR_SPLIT, EffectType.NINE_SPLIT,
    EffectType.MIRROR_QUAD -> OverlayKind.GRID

    // Glitch family -> slice bars, scanlines and RGB offsets.
    EffectType.GLITCH, EffectType.RGB_SPLIT, EffectType.CHROMATIC_ABERRATION, EffectType.DIGITAL_TEAR,
    EffectType.DATAMOSH_LOOK, EffectType.SCANLINE_JITTER, EffectType.SIGNAL_LOSS, EffectType.HOLOGRAM,
    EffectType.VHS_RETRO, EffectType.VHS_REWIND, EffectType.CRT_SCREEN, EffectType.SUPER_8,
    EffectType.CAMCORDER_90S, EffectType.FLICKER_8MM, EffectType.OLD_FILM_SCRATCHES -> OverlayKind.GLITCH

    // Light / glow -> travelling flare or leak.
    EffectType.LIGHT_LEAK, EffectType.RAINBOW_LEAK, EffectType.ANAMORPHIC_FLARE, EffectType.GOD_RAYS,
    EffectType.STROBE_FLASH, EffectType.NEON_EDGES, EffectType.PRISM, EffectType.SPARKLES -> OverlayKind.LIGHT

    // Particles -> drifting specks.
    EffectType.SNOW, EffectType.RAIN, EffectType.CONFETTI, EffectType.HEARTS -> OverlayKind.PARTICLES

    // Distortion -> concentric ripple rings.
    EffectType.WAVE, EffectType.GLASS_RIPPLE, EffectType.SWIRL, EffectType.BULGE, EffectType.FISHEYE,
    EffectType.TINY_PLANET, EffectType.KALEIDOSCOPE, EffectType.MIRROR -> OverlayKind.RIPPLE

    // Speed / reverse / keying have no pixels of their own.
    else -> OverlayKind.NONE
}

private fun Effect.intensity(): Float =
    (params["intensity"] ?: params["amount"] ?: params["strength"] ?: params["mix"] ?: 0.5f)
        .coerceIn(0f, 1f)

private fun EffectType.washColor(): Color = when (this) {
    EffectType.WARM_TONE, EffectType.SEPIA, EffectType.VINTAGE, EffectType.FADE, EffectType.SUPER_8 -> Color(0xFFFFB066)
    EffectType.COOL_TONE, EffectType.NIGHT_VISION, EffectType.THERMAL -> Color(0xFF5FC8FF)
    EffectType.CYBERPUNK, EffectType.DUOTONE, EffectType.NEON_EDGES -> Color(0xFFFF4FD8)
    EffectType.GRAYSCALE, EffectType.NOIR, EffectType.COMIC, EffectType.SKETCH -> Color(0xFFB8C4D8)
    EffectType.INVERT, EffectType.POSTERIZE, EffectType.OIL_PAINT -> Color(0xFF9B7BFF)
    EffectType.SATURATION, EffectType.VIBRANCE -> Color(0xFFFF6FA5)
    EffectType.BRIGHTNESS, EffectType.EXPOSURE, EffectType.HIGHLIGHTS, EffectType.WHITES, EffectType.RETOUCH -> Color(0xFFFFF3D6)
    else -> Color(0xFF8FB8FF)
}

/**
 * Live effect preview layer.
 *
 * The editor preview plays through a Media3 `PlayerView` (a `SurfaceView`), so
 * GPU effects cannot be baked into the surface without re-encoding. This layer
 * paints a lightweight, translucent visualisation of every enabled effect on the
 * clip under the playhead, driven by `playheadMs` so scrubbing animates it.
 *
 * It never paints an opaque rectangle, which is what keeps the preview from
 * turning black when an effect is applied or while scrubbing.
 */
@Composable
fun PreviewEffectLayer(
    clip: Clip?,
    playheadMs: Long,
    modifier: Modifier = Modifier,
) {
    val theme = LocalArkTheme.current
    val effects = remember(clip?.id, clip?.effects) {
        clip?.effects?.filter {
            it.enabled &&
                it.type.overlayKind() != OverlayKind.NONE &&
                !(android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
                    it.type == com.ruakstudio.arkeditor.model.EffectType.GAUSSIAN_BLUR)
        }.orEmpty()
    }
    if (effects.isEmpty()) return

    val seconds = playheadMs / 1000f
    val accent = theme.accent
    val secondary = theme.spec.secondary
    val ambient = theme.ambientMotionEnabled

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        effects.forEachIndexed { index, effect ->
            val power = effect.intensity()
            val phase = if (ambient) seconds * 0.6f + index * 0.37f else index * 0.37f
            when (effect.type.overlayKind()) {
                OverlayKind.WASH -> drawWash(w, h, effect.type.washColor(), power, phase)
                OverlayKind.VIGNETTE -> drawVignette(w, h, power)
                OverlayKind.HAZE -> drawHaze(w, h, accent, power, phase)
                OverlayKind.STREAKS -> drawStreaks(w, h, secondary, power, phase)
                OverlayKind.GRID -> drawGrid(w, h, accent, power, phase)
                OverlayKind.GLITCH -> drawGlitch(w, h, accent, secondary, power, phase)
                OverlayKind.LIGHT -> drawLight(w, h, accent, secondary, power, phase)
                OverlayKind.PARTICLES -> drawParticles(w, h, accent, secondary, power, phase)
                OverlayKind.RIPPLE -> drawRipple(w, h, accent, secondary, power, phase)
                OverlayKind.NONE -> Unit
            }
        }
    }
}

private fun DrawScope.drawWash(w: Float, h: Float, color: Color, power: Float, phase: Float) {
    val alpha = 0.05f + 0.16f * power
    drawRect(color.copy(alpha = alpha))
    // A slow diagonal sheen keeps the wash feeling alive without hiding detail.
    val sweep = w * ((phase * 0.35f) % 1f)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.05f * power), Color.Transparent),
            startX = sweep - w * 0.25f,
            endX = sweep + w * 0.25f,
        ),
    )
}

private fun DrawScope.drawVignette(w: Float, h: Float, power: Float) {
    val radius = maxOf(w, h) * 0.75f
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.10f + 0.30f * power)),
            center = Offset(w / 2f, h / 2f),
            radius = radius,
        ),
    )
}

private fun DrawScope.drawHaze(w: Float, h: Float, accent: Color, power: Float, phase: Float) {
    val center = Offset(w * (0.35f + 0.3f * sin(phase)), h * 0.5f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.10f + 0.18f * power), Color.Transparent),
            center = center,
            radius = w * 0.6f,
        ),
        radius = w * 0.6f,
        center = center,
    )
    for (ring in 1..3) {
        drawCircle(
            color = Color.White.copy(alpha = 0.04f * power),
            radius = w * 0.18f * ring,
            center = Offset(w / 2f, h / 2f),
            style = Stroke(width = 6f.dp.toPx()),
        )
    }
}

private fun DrawScope.drawStreaks(w: Float, h: Float, secondary: Color, power: Float, phase: Float) {
    val shift = sin(phase * 2f) * w * 0.10f
    for (i in 0 until 6) {
        val y = h * (0.12f + i * 0.15f)
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, secondary.copy(alpha = 0.10f + 0.18f * power), Color.Transparent),
            ),
            start = Offset(-w * 0.1f + shift, y),
            end = Offset(w * 1.1f + shift, y),
            strokeWidth = h * 0.035f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawGrid(w: Float, h: Float, accent: Color, power: Float, phase: Float) {
    val cells = 8
    val cw = w / cells
    val ch = h / cells
    val block = 1f - 0.45f * power * (0.5f + 0.5f * sin(phase))
    for (row in 0 until cells) {
        for (col in 0 until cells) {
            val seed = (row * cells + col) * 0.37f
            if (abs(sin(seed + phase)) < 0.35f) continue
            val size = cw * block
            drawRect(
                color = accent.copy(alpha = 0.05f + 0.10f * power),
                topLeft = Offset(col * cw + (cw - size) / 2f, row * ch + (ch - size) / 2f),
                size = Size(size, size),
            )
        }
    }
}

private fun DrawScope.drawGlitch(w: Float, h: Float, accent: Color, secondary: Color, power: Float, phase: Float) {
    for (i in 0 until 5) {
        val y = h * (0.08f + i * 0.18f)
        val shift = sin(phase * 6f + i * 1.7f) * w * 0.06f * power
        drawRect(accent.copy(alpha = 0.06f + 0.12f * power), Offset(shift, y), Size(w, h * 0.035f))
        drawRect(secondary.copy(alpha = 0.05f + 0.10f * power), Offset(-shift, y + h * 0.03f), Size(w, h * 0.02f))
    }
    for (i in 0 until 10) {
        val y = h * (0.05f + i * 0.1f)
        drawLine(Color.Black.copy(alpha = 0.10f * power), Offset(0f, y), Offset(w, y), 1.5f.dp.toPx())
    }
}

private fun DrawScope.drawLight(w: Float, h: Float, accent: Color, secondary: Color, power: Float, phase: Float) {
    val center = Offset(w * (0.2f + 0.6f * ((phase * 0.5f) % 1f)), h * 0.42f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f * power),
                accent.copy(alpha = 0.14f * power),
                secondary.copy(alpha = 0.06f * power),
                Color.Transparent,
            ),
            center = center,
            radius = w * 0.55f,
        ),
        radius = w * 0.55f,
        center = center,
    )
    drawLine(Color.White.copy(alpha = 0.10f * power), Offset(0f, center.y), Offset(w, center.y), 2f.dp.toPx())
}

private fun DrawScope.drawParticles(w: Float, h: Float, accent: Color, secondary: Color, power: Float, phase: Float) {
    val count = 26
    for (i in 0 until count) {
        val seed = i * 0.83f
        val x = w * ((seed * 0.41f + phase * 0.12f) % 1f)
        val y = h * ((seed * 0.67f + phase * 0.22f) % 1f)
        val color = if (i % 3 == 0) secondary else accent
        drawCircle(color.copy(alpha = 0.10f + 0.22f * power), (1.2f + (i % 3) * 0.8f).dp.toPx(), Offset(x, y))
    }
}

private fun DrawScope.drawRipple(w: Float, h: Float, accent: Color, secondary: Color, power: Float, phase: Float) {
    val c = Offset(w / 2f, h / 2f)
    for (ring in 1..4) {
        val r = w * 0.09f * ring * (0.8f + 0.3f * sin(phase + ring))
        drawCircle(
            color = if (ring % 2 == 0) secondary else accent,
            radius = r,
            center = c,
            style = Stroke(width = 1.6f.dp.toPx()),
            alpha = 0.10f + 0.16f * power,
        )
    }
    // Mirror-style centre seam for mirror / kaleidoscope effects.
    drawLine(Color.White.copy(alpha = 0.08f * power), Offset(w / 2f, 0f), Offset(w / 2f, h), 1.2f.dp.toPx())
}

/** Kept so the ripple path helper stays available for future distortion presets. */
internal fun ripplePath(w: Float, h: Float, phase: Float): Path = Path().apply {
    moveTo(0f, h / 2f)
    val steps = 24
    for (i in 0..steps) {
        val f = i / steps.toFloat()
        lineTo(f * w, h / 2f + sin(f * 8f + phase) * h * 0.08f)
    }
}