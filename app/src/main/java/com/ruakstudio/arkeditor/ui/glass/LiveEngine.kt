package com.ruakstudio.arkeditor.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.unit.dp
import com.ruakstudio.arkeditor.engine.ArkLiveEngine
import com.ruakstudio.arkeditor.ui.theme.ArkRuntimeTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Next-gen Live Canvas Engine backdrop.
 *
 * Four modes, three of them alive and one deliberately calm:
 *  - LIQUID_PRISM  : iridescent glass ribbons, refractive bokeh, floating glass dust
 *  - CYBER_GRID    : perspective neon grid, sweeping scan beam, pulsing data nodes
 *  - CINEMA_AURORA : sweeping cinema spectrum waves with audio-pulse shimmer
 *  - OFF           : zero motion, static liquid-glass depth (themed in Light AND Dark)
 *
 * The ticker is frame-capped by the active quality (`Low 20 FPS` / `Balanced 30 FPS`)
 * and stops entirely when the host scrolls off-screen, when ambient motion is paused
 * (battery saver, reduced motion, editor playback) or when the mode is `OFF`.
 */
@Composable
fun LiveEngineBackground(
    theme: ArkRuntimeTheme,
    modifier: Modifier = Modifier,
) {
    var millis by remember { mutableLongStateOf(0L) }
    var onScreen by remember { mutableStateOf(true) }
    val animate = theme.liveCanvasAnimating && onScreen
    LaunchedEffect(animate, theme.liveFrameIntervalMs) {
        if (!animate) return@LaunchedEffect
        var last = 0L
        while (true) {
            androidx.compose.animation.core.withInfiniteAnimationFrameMillis { now ->
                if (now - last >= theme.liveFrameIntervalMs) {
                    last = now
                    millis = now
                }
            }
        }
    }
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(theme.spec.backgroundDeep)
            .onVisibilityChanged { visible -> onScreen = visible },
    ) {
        val t = millis / 1000f
        drawRect(Brush.verticalGradient(listOf(theme.spec.background, theme.spec.backgroundDeep)))
        when (theme.liveEngine) {
            ArkLiveEngine.LIQUID_PRISM -> liquidPrism(t, theme)
            ArkLiveEngine.CYBER_GRID -> cyberGrid(t, theme)
            ArkLiveEngine.CINEMA_AURORA -> cinemaAurora(t, theme)
            ArkLiveEngine.OFF -> calmGlassDepth(theme)
        }
    }
}

/** Calm, static liquid-glass depth for the "Off" mode — never a flat box, in either theme. */
private fun DrawScope.calmGlassDepth(theme: ArkRuntimeTheme) {
    val w = size.width
    val h = size.height
    val orbs = listOf(
        Triple(theme.spec.auroraA, Offset(w * 0.18f, h * 0.14f), w * 0.78f),
        Triple(theme.spec.auroraB, Offset(w * 0.88f, h * 0.32f), w * 0.66f),
        Triple(theme.spec.auroraC, Offset(w * 0.14f, h * 0.80f), w * 0.72f),
        Triple(theme.spec.auroraD, Offset(w * 0.84f, h * 0.88f), w * 0.60f),
    )
    val strength = if (theme.spec.isLight) 0.30f else 0.40f
    orbs.forEach { (color, center, radius) ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = strength), Color.Transparent),
                center = center,
                radius = radius,
            ),
            center = center,
            radius = radius,
        )
    }
    // One static specular sweep so the surface still reads as glass, not paint.
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (theme.spec.isLight) 0.55f else 0.10f),
                Color.Transparent,
            ),
            start = Offset(0f, 0f),
            end = Offset(w * 0.9f, h * 0.55f),
        ),
    )
    if (theme.spec.filmStripAccent) {
        val slotH = 16f
        val gap = 26f
        var y = 24f
        while (y < h) {
            val tint = theme.accent.copy(alpha = if (theme.spec.isLight) 0.10f else 0.07f)
            drawRoundRect(tint, Offset(10f, y), Size(12f, slotH), CornerRadius(3f, 3f))
            drawRoundRect(tint, Offset(w - 22f, y), Size(12f, slotH), CornerRadius(3f, 3f))
            y += slotH + gap
        }
    }
}

/** Liquid Prism Flow — iridescent ribbons, refractive bokeh orbs and floating glass dust. */
private fun DrawScope.liquidPrism(t: Float, theme: ArkRuntimeTheme) {
    val w = size.width
    val h = size.height
    val palette = listOf(theme.spec.auroraA, theme.spec.auroraB, theme.spec.auroraC, theme.spec.auroraD)
    val glow = if (theme.spec.isLight) 0.55f else 0.85f

    // Three flowing ribbons built from a sine-modulated polyline.
    for (ribbon in 0 until 3) {
        val color = palette[ribbon % palette.size]
        val path = Path()
        val steps = 48
        var first = true
        for (i in 0..steps) {
            val f = i / steps.toFloat()
            val x = f * w
            val y = h * (0.30f + 0.20f * ribbon) +
                sin(f * 5.2f + t * (0.55f + 0.18f * ribbon) + ribbon * 1.7f) * h * 0.09f +
                sin(f * 11f - t * 0.8f + ribbon) * h * 0.03f
            if (first) {
                path.moveTo(x, y)
                first = false
            } else {
                path.lineTo(x, y)
            }
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    color.copy(alpha = 0.05f),
                    color.copy(alpha = 0.42f * glow),
                    palette[(ribbon + 2) % palette.size].copy(alpha = 0.34f * glow),
                    color.copy(alpha = 0.05f),
                ),
            ),
            style = Stroke(width = (10f + ribbon * 7f).dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
    }

    // Refractive bokeh orbs drifting on slow Lissajous paths.
    for (i in 0 until 14) {
        val seed = i * 1.37f
        val cx = w * (0.5f + 0.42f * sin(t * 0.21f + seed))
        val cy = h * (0.5f + 0.38f * cos(t * 0.17f + seed * 1.3f))
        val radius = w * (0.05f + 0.05f * abs(sin(seed + t * 0.3f)))
        val color = palette[i % palette.size]
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = 0.34f * glow),
                    color.copy(alpha = 0.10f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = radius,
            ),
            center = Offset(cx, cy),
            radius = radius,
        )
        drawCircle(color.copy(alpha = 0.5f * glow), 1.6f.dp.toPx(), Offset(cx, cy), style = Stroke(1f.dp.toPx()))
    }

    // Floating glass dust: tiny twinkling specks rising slowly.
    for (i in 0 until 36) {
        val seed = i * 0.91f
        val x = w * ((seed * 0.37f) % 1f)
        val rise = (t * (0.012f + 0.006f * (i % 5)) + seed * 0.13f) % 1f
        val y = h * (1f - rise)
        val twinkle = 0.25f + 0.35f * abs(sin(t * 1.4f + seed))
        drawCircle(
            color = Color.White.copy(alpha = twinkle * (if (theme.spec.isLight) 0.8f else 0.5f)),
            radius = (1.1f + (i % 3) * 0.5f).dp.toPx(),
            center = Offset(x, y),
        )
    }
}

/** Cyber Grid Scan — perspective neon grid, sweeping scan beam and pulsing data nodes. */
private fun DrawScope.cyberGrid(t: Float, theme: ArkRuntimeTheme) {
    val w = size.width
    val h = size.height
    val horizon = h * 0.46f
    val vanish = Offset(w * 0.5f, horizon)
    val gridColor = theme.spec.primary.copy(alpha = if (theme.spec.isLight) 0.30f else 0.42f)
    val lineWidth = 1.2f.dp.toPx()

    // Vertical rails converging on the vanishing point.
    for (i in -10..10) {
        val x = w * 0.5f + i * w * 0.16f
        drawLine(gridColor, vanish, Offset(x, h), lineWidth)
    }
    // Horizontal rails with exponential spacing scrolling toward the viewer.
    for (i in 0 until 16) {
        val phase = ((i / 16f) + (t * 0.12f)) % 1f
        val y = horizon + (h - horizon) * exp(phase * 3.2f - 3.2f + 0.35f).coerceIn(0f, 1f)
        drawLine(gridColor.copy(alpha = gridColor.alpha * (0.35f + 0.65f * phase)), Offset(0f, y), Offset(w, y), lineWidth)
    }

    // Sweeping scan beam: a soft vertical band plus a bright leading edge.
    val beamX = w * ((t * 0.22f) % 1.4f - 0.2f)
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                theme.spec.secondary.copy(alpha = 0.22f),
                theme.spec.secondary.copy(alpha = 0.05f),
                Color.Transparent,
            ),
            start = Offset(beamX - w * 0.22f, 0f),
            end = Offset(beamX + w * 0.22f, 0f),
        ),
    )
    drawLine(theme.spec.secondary.copy(alpha = 0.75f), Offset(beamX, 0f), Offset(beamX, h), 2f.dp.toPx())

    // Pulsing data nodes on a coarse grid.
    for (row in 0 until 4) {
        for (col in 0 until 5) {
            val seed = row * 5 + col
            val pulse = 0.35f + 0.65f * abs(sin(t * 1.6f + seed * 0.9f))
            val x = w * (0.12f + col * 0.19f)
            val y = horizon + (h - horizon) * (0.12f + row * 0.22f)
            val color = if ((row + col) % 3 == 0) theme.spec.tertiary else theme.spec.primary
            drawCircle(color.copy(alpha = 0.55f * pulse), (2.2f + 1.6f * pulse).dp.toPx(), Offset(x, y))
            drawCircle(color.copy(alpha = 0.22f * pulse), (7f + 5f * pulse).dp.toPx(), Offset(x, y), style = Stroke(1f.dp.toPx()))
        }
    }

    // Horizon glow line.
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, theme.spec.primary.copy(alpha = 0.28f), Color.Transparent),
        ),
        topLeft = Offset(0f, horizon - h * 0.05f),
        size = Size(w, h * 0.10f),
    )
}

/** Cinema Aurora Wave — layered cinema spectrum with an audio-pulse shimmer. */
private fun DrawScope.cinemaAurora(t: Float, theme: ArkRuntimeTheme) {
    val w = size.width
    val h = size.height
    val palette = listOf(theme.spec.auroraA, theme.spec.auroraB, theme.spec.auroraC, theme.spec.auroraD)
    val glow = if (theme.spec.isLight) 0.5f else 0.8f

    for (layer in 0 until 3) {
        val color = palette[layer % palette.size]
        val baseY = h * (0.34f + 0.16f * layer)
        val amp = h * (0.10f - 0.02f * layer)
        val speed = 0.5f + 0.22f * layer
        val path = Path()
        val steps = 56
        path.moveTo(0f, h)
        for (i in 0..steps) {
            val f = i / steps.toFloat()
            val x = f * w
            val y = baseY +
                sin(f * 6.0f + t * speed + layer * 1.9f) * amp +
                sin(f * 13.5f - t * speed * 1.4f + layer) * amp * 0.35f
            path.lineTo(x, y)
        }
        path.lineTo(w, h)
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.30f * glow), Color.Transparent),
                startY = baseY - amp,
                endY = h,
            ),
        )
        // Bright crest line so the wave reads as light, not fog.
        val crest = Path()
        for (i in 0..steps) {
            val f = i / steps.toFloat()
            val x = f * w
            val y = baseY +
                sin(f * 6.0f + t * speed + layer * 1.9f) * amp +
                sin(f * 13.5f - t * speed * 1.4f + layer) * amp * 0.35f
            if (i == 0) crest.moveTo(x, y) else crest.lineTo(x, y)
        }
        drawPath(crest, color.copy(alpha = 0.55f * glow), style = Stroke(1.6f.dp.toPx()))
    }

    // Audio-pulse shimmer along the bottom third.
    val beat = 0.5f + 0.5f * sin(t * 2.4f)
    val bars = 40
    val barW = w / bars
    for (i in 0 until bars) {
        val seed = i * 0.63f
        val amp = (0.25f + 0.75f * abs(sin(seed + t * 1.1f))) * (0.4f + 0.6f * beat)
        val barH = h * 0.16f * amp
        val color = palette[i % palette.size]
        drawRoundRect(
            color = color.copy(alpha = 0.34f * glow),
            topLeft = Offset(i * barW + barW * 0.25f, h - barH),
            size = Size(barW * 0.5f, barH),
            cornerRadius = CornerRadius(barW * 0.25f, barW * 0.25f),
        )
    }

    // Slow aurora curtain sweeping across the top.
    val curtainX = w * (0.2f + 0.6f * (0.5f + 0.5f * sin(t * 0.18f)))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.spec.secondary.copy(alpha = 0.26f * glow), Color.Transparent),
            center = Offset(curtainX, h * 0.12f),
            radius = w * 0.7f,
        ),
        center = Offset(curtainX, h * 0.12f),
        radius = w * 0.7f,
    )
}