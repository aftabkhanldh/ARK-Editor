package com.ruakstudio.arkeditor.ui.glass

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.ruakstudio.arkeditor.engine.ArkLiveEngine
import com.ruakstudio.arkeditor.ui.theme.ArkRuntimeTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Videography-themed live backdrops, capped near 30 FPS. Frozen when ambient motion is off. */
@Composable
fun LiveEngineBackground(theme: ArkRuntimeTheme, modifier: Modifier = Modifier) {
    var millis by remember { mutableLongStateOf(0L) }
    if (theme.ambientMotionEnabled) {
        LaunchedEffect(Unit) {
            while (true) {
                withInfiniteAnimationFrameMillis { if (it - millis >= 33L) millis = it }
            }
        }
    }
    Canvas(modifier.fillMaxSize().background(theme.spec.backgroundDeep)) {
        val t = millis / 1000f
        drawRect(Brush.verticalGradient(listOf(theme.spec.background, theme.spec.backgroundDeep)))
        when (theme.liveEngine) {
            ArkLiveEngine.EDIT_BAY -> editBay(t, theme)
            ArkLiveEngine.LENS -> lens(t, theme)
            ArkLiveEngine.SCOPE -> scope(t, theme)
            ArkLiveEngine.OFF -> Unit
        }
    }
}

/** Multitrack timeline scrolling under a playhead, with a dancing audio waveform. */
private fun DrawScope.editBay(t: Float, theme: ArkRuntimeTheme) {
    val colors = listOf(theme.spec.primary, theme.spec.secondary, theme.spec.tertiary)
    val trackH = size.height / 14f
    for (row in 0 until 6) {
        val y = size.height * 0.08f + row * trackH * 1.5f
        val clip = size.width * (0.28f + 0.07f * (row % 3))
        val shift = (t * (18f + row * 9f)) % (clip + 14f)
        var x = -shift
        var i = 0
        while (x < size.width) {
            drawRoundRect(colors[(row + i) % 3].copy(alpha = 0.16f), Offset(x, y), Size(clip, trackH), CornerRadius(10f))
            drawRect(colors[(row + i) % 3].copy(alpha = 0.55f), Offset(x, y), Size(5f, trackH))
            x += clip + 14f
            i++
        }
    }
    val base = size.height * 0.86f
    var x = 0f
    var i = 0
    while (x < size.width) {
        val amp = abs(sin(i * 0.41f + t * 3f) * cos(i * 0.13f - t)) * size.height * 0.07f + 3f
        drawRoundRect(theme.spec.primary.copy(alpha = 0.45f), Offset(x, base - amp), Size(6f, amp * 2f), CornerRadius(3f))
        x += 12f
        i++
    }
    val head = size.width / 2f
    drawLine(theme.spec.secondary, Offset(head, size.height * 0.05f), Offset(head, size.height * 0.95f), 3f)
    drawCircle(theme.spec.secondary, 10f, Offset(head, size.height * 0.05f))
}

/** Cinema camera viewfinder: breathing aperture, focus brackets, thirds grid, REC lamp. */
private fun DrawScope.lens(t: Float, theme: ArkRuntimeTheme) {
    val w = size.width
    val h = size.height
    val faint = theme.spec.text.copy(alpha = 0.09f)
    for (k in 1..2) {
        drawLine(faint, Offset(w * k / 3f, 0f), Offset(w * k / 3f, h), 2f)
        drawLine(faint, Offset(0f, h * k / 3f), Offset(w, h * k / 3f), 2f)
    }
    val c = Offset(w / 2f, h * 0.42f)
    for (ring in 1..4) {
        drawCircle(theme.spec.primary.copy(alpha = 0.22f - ring * 0.035f), w * 0.12f * ring, c, style = Stroke(3f))
    }
    val open = w * (0.17f + 0.05f * sin(t * 0.8f))
    rotate(t * 12f, c) {
        for (b in 0 until 8) {
            val a = b * PI.toFloat() / 4f
            val from = c + Offset(cos(a), sin(a)) * open
            val to = c + Offset(cos(a + 1.25f), sin(a + 1.25f)) * (w * 0.34f)
            drawLine(theme.spec.secondary.copy(alpha = 0.3f), from, to, 5f)
        }
    }
    val half = w * (0.16f + 0.03f * sin(t * 2.2f))
    val arm = 34f
    for (sx in listOf(-1f, 1f)) for (sy in listOf(-1f, 1f)) {
        val p = c + Offset(sx * half, sy * half)
        drawLine(theme.spec.primary, p, p - Offset(sx * arm, 0f), 4f)
        drawLine(theme.spec.primary, p, p - Offset(0f, sy * arm), 4f)
    }
    if ((t % 1.4f) < 0.9f) drawCircle(theme.spec.danger, 11f, Offset(34f, h * 0.06f))
    for (i in 0 until 28) {
        val lit = i < (14 + 10 * sin(t * 4f)).toInt()
        val col = if (i > 22) theme.spec.danger else theme.spec.primary
        drawRect(col.copy(alpha = if (lit) 0.6f else 0.12f), Offset(24f + i * (w - 48f) / 28f, h * 0.9f), Size((w - 48f) / 28f - 5f, 14f))
    }
}

/** Colorist suite: RGB waveform monitor, vectorscope and a running film strip. */
private fun DrawScope.scope(t: Float, theme: ArkRuntimeTheme) {
    val w = size.width
    val h = size.height
    for (g in 0..6) {
        val y = h * 0.08f + g * h * 0.05f
        drawLine(theme.spec.text.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), 1.5f)
    }
    listOf(theme.spec.secondary, theme.spec.primary, theme.spec.tertiary).forEachIndexed { ch, color ->
        var x = 0f
        while (x < w) {
            val level = sin(x * 0.014f + t * 1.4f + ch * 1.7f) * 0.6f + sin(x * 0.041f - t * 2.1f + ch) * 0.4f
            val y = h * 0.23f + level * h * 0.1f
            for (d in 0..3) drawCircle(color.copy(alpha = 0.5f - d * 0.11f), 2.6f, Offset(x, y + d * 11f))
            x += 9f
        }
    }
    val c = Offset(w / 2f, h * 0.6f)
    val r = w * 0.32f
    drawCircle(theme.spec.text.copy(alpha = 0.14f), r, c, style = Stroke(2f))
    drawCircle(theme.spec.text.copy(alpha = 0.08f), r * 0.55f, c, style = Stroke(2f))
    for (i in 0 until 160) {
        val a = i * 0.39f + t * 0.5f
        val d = r * (0.15f + 0.8f * abs(sin(i * 1.7f + t)))
        val col = listOf(theme.spec.primary, theme.spec.secondary, theme.spec.tertiary)[i % 3]
        drawCircle(col.copy(alpha = 0.4f), 3f, c + Offset(cos(a) * d, sin(a) * d * 0.7f))
    }
    val top = h * 0.88f
    val frame = 120f
    var x = -((t * 60f) % frame)
    while (x < w) {
        drawRoundRect(theme.spec.primary.copy(alpha = 0.18f), Offset(x + 8f, top + 18f), Size(frame - 16f, 64f), CornerRadius(8f))
        for (k in 0 until 4) {
            drawRect(theme.spec.text.copy(alpha = 0.25f), Offset(x + 10f + k * 28f, top), Size(14f, 10f))
            drawRect(theme.spec.text.copy(alpha = 0.25f), Offset(x + 10f + k * 28f, top + 90f), Size(14f, 10f))
        }
        x += frame
    }
}
