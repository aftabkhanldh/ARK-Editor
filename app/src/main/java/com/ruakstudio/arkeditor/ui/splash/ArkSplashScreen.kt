package com.ruakstudio.arkeditor.ui.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val SplashInk = Color(0xFFF4F7FF)
private val SplashViolet = Color(0xFF8B6BFF)
private val SplashCyan = Color(0xFF3FE0FF)
private val SplashMagenta = Color(0xFFFF5FD2)
private val SplashAmber = Color(0xFFFFB86B)
private val SplashDeep = Color(0xFF05060F)

/**
 * Live 3D reflective liquid-glass splash screen.
 *
 * Uses the full 9:16 brand artwork (`ark_splash_nextgen.webp`) while overlaying:
 *  - a breathing holographic aura pulse behind/around the crystal `A` emblem
 *  - a travelling diagonal specular glass sheen across the logo and title
 *  - a live stereo waveform & glowing playhead timeline scanner
 *  - floating prism sparkles
 *  - a smooth 3D reflective loading bar synced to startup progress
 *  - a frosted reflective credit pill fading in smoothly
 *
 * Held for at least 3.2 seconds by [com.ruakstudio.arkeditor.MainActivity].
 */
@Composable
fun ArkSplashScreen(
    startupProgress: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val progress = startupProgress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "splash_progress",
    )

    val sweepPhase = if (reduceMotion) {
        0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "splash_sweep")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "splash_sweep_phase",
        )
        value
    }
    val waveTime = if (reduceMotion) {
        1.2f
    } else {
        val transition = rememberInfiniteTransition(label = "splash_wave")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 40f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5_200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "splash_wave_time",
        )
        value
    }
    val pulse by if (reduceMotion) {
        remember { mutableStateOf(0.5f) }
    } else {
        val transition = rememberInfiniteTransition(label = "splash_pulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_550, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "splash_pulse_val",
        )
    }

    var pillVisible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            pillVisible = true
        } else {
            delay(380)
            pillVisible = true
        }
    }
    val pillAlpha by animateFloatAsState(
        targetValue = if (pillVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing),
        label = "splash_pill_alpha",
    )
    val pillOffset by animateFloatAsState(
        targetValue = if (pillVisible) 0f else 28f,
        animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing),
        label = "splash_pill_offset",
    )

    Box(modifier = modifier.fillMaxSize().background(SplashDeep)) {
        Image(
            painter = painterResource(R.drawable.ark_splash_nextgen),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Subtle breathing cinema zoom on the 9:16 aurora backdrop
                    val zoom = if (reduceMotion) 1f else 1f + 0.03f * pulse
                    scaleX = zoom
                    scaleY = zoom
                },
        )

        // Feathered obsidian scrim over ONLY the lower control band so the artwork's
        // baked bar/credits stay hidden while the emblem + "ARK Editor" title stay vivid.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.59f to Color.Transparent,
                        0.68f to SplashDeep.copy(alpha = 0.94f),
                        0.74f to SplashDeep,
                        1.00f to SplashDeep,
                    ),
                ),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Pulsing holographic aura ring around the crystal 'A' emblem
            val emblemCenter = Offset(w * 0.50f, h * 0.34f)
            val auraR = w * (0.28f + 0.08f * pulse)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SplashCyan.copy(alpha = 0.14f + 0.08f * pulse),
                        SplashViolet.copy(alpha = 0.10f),
                        SplashAmber.copy(alpha = 0.04f),
                        Color.Transparent,
                    ),
                    center = emblemCenter,
                    radius = auraR,
                ),
                radius = auraR,
                center = emblemCenter,
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        SplashCyan.copy(alpha = 0.32f),
                        SplashMagenta.copy(alpha = 0.25f),
                        SplashAmber.copy(alpha = 0.28f),
                        Color.Transparent,
                    ),
                    center = emblemCenter,
                ),
                radius = w * (0.23f + 0.04f * pulse),
                center = emblemCenter,
                style = Stroke(width = 1.6f.dp.toPx()),
            )

            // 2. Diagonal 3D glass specular sweep across the emblem + wordmark
            val bandCenter = w * (-0.30f + 1.60f * sweepPhase)
            val bandHalf = w * 0.15f
            val slant = h * 0.08f
            val sweep = Path().apply {
                moveTo(bandCenter - bandHalf, h * 0.05f)
                lineTo(bandCenter + bandHalf, h * 0.05f)
                lineTo(bandCenter + bandHalf + slant, h * 0.64f)
                lineTo(bandCenter - bandHalf + slant, h * 0.64f)
                close()
            }
            drawPath(
                path = sweep,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.16f),
                        SplashCyan.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    startX = bandCenter - bandHalf,
                    endX = bandCenter + bandHalf,
                ),
            )

            // 3. Live glowing timeline waveform pulse + travelling playhead
            val baseY = h * 0.665f
            val bars = 48
            val barW = (w * 0.88f) / bars
            val startX = w * 0.06f
            drawLine(
                color = SplashViolet.copy(alpha = 0.32f),
                start = Offset(startX, baseY),
                end = Offset(w * 0.94f, baseY),
                strokeWidth = 1.4f.dp.toPx(),
            )
            for (i in 0 until bars) {
                val seed = i * 0.52f
                val env = sin((i.toFloat() / bars) * Math.PI).toFloat().coerceIn(0.18f, 1f)
                val amp = abs(sin(seed * 1.6f + waveTime * 1.15f) * cos(seed * 0.7f - waveTime * 0.55f))
                val barH = h * 0.044f * env * (0.20f + 0.95f * amp)
                val color = when (i % 4) {
                    0 -> SplashCyan
                    1 -> SplashViolet
                    2 -> SplashMagenta
                    else -> SplashAmber
                }
                val bx = startX + i * barW + barW * 0.25f
                drawRoundRect(
                    color = color.copy(alpha = 0.72f),
                    topLeft = Offset(bx, baseY - barH),
                    size = Size(barW * 0.50f, barH * 1.5f),
                    cornerRadius = CornerRadius(barW * 0.25f, barW * 0.25f),
                )
            }
            val headX = w * (0.08f + 0.84f * ((waveTime * 0.11f) % 1f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.90f), SplashCyan.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(headX, baseY),
                    radius = w * 0.09f,
                ),
                center = Offset(headX, baseY),
                radius = w * 0.09f,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.88f),
                start = Offset(headX, baseY - h * 0.055f),
                end = Offset(headX, baseY + h * 0.025f),
                strokeWidth = 2f.dp.toPx(),
            )

            // 4. Floating prism micro-sparkles across the upper backdrop
            for (i in 0 until 26) {
                val seed = i * 1.37f
                val x = w * ((seed * 0.31f + waveTime * 0.005f) % 1f)
                val y = h * (0.08f + 0.56f * ((seed * 0.59f + waveTime * 0.002f) % 1f))
                val twinkle = 0.22f + 0.45f * abs(sin(waveTime * 0.95f + seed))
                val dotColor = if (i % 3 == 0) SplashCyan else if (i % 3 == 1) SplashAmber else Color.White
                drawCircle(dotColor.copy(alpha = twinkle), (1.0f + (i % 3) * 0.7f).dp.toPx(), Offset(x, y))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))

            Text(
                text = when {
                    animatedProgress < 0.38f -> "Initializing Live Glass Engine… ${(animatedProgress * 100).toInt()}%"
                    animatedProgress < 0.75f -> "Warming Media3 & Shaders… ${(animatedProgress * 100).toInt()}%"
                    else -> "Ready to create… ${(animatedProgress * 100).toInt()}%"
                },
                fontFamily = ArkFonts.Body,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = SplashInk.copy(alpha = 0.90f),
            )
            Spacer(Modifier.height(10.dp))
            SplashProgressBar(progress = animatedProgress, reduceMotion = reduceMotion)
            Spacer(Modifier.height(20.dp))

            // 3D reflective frosted credit pill — exact brand & legal credits.
            val pillShape = RoundedCornerShape(26.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = pillAlpha
                        translationY = pillOffset.dp.toPx()
                    }
                    .clip(pillShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.19f), Color.White.copy(alpha = 0.06f)),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.55f),
                                SplashCyan.copy(alpha = 0.25f),
                                SplashAmber.copy(alpha = 0.30f),
                            ),
                        ),
                        shape = pillShape,
                    ),
            ) {
                // Top curved 3D glass reflection highlight
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Presented by",
                        fontFamily = ArkFonts.Body,
                        fontSize = 11.sp,
                        color = SplashInk.copy(alpha = 0.74f),
                    )
                    Text(
                        text = "RUAK STUDIO",
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 1.4.sp,
                        color = SplashAmber,
                    )
                    Text(
                        text = "Developed by Aftab Khan",
                        fontFamily = ArkFonts.Body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = SplashInk,
                    )
                    Text(
                        text = "ARK Editor\u2122 \u00A9 2027 Ruak Studio",
                        fontFamily = ArkFonts.Body,
                        fontSize = 11.sp,
                        color = SplashInk.copy(alpha = 0.68f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** 3D glossy liquid-glass progress bar with travelling specular shimmer. */
@Composable
private fun SplashProgressBar(progress: Float, reduceMotion: Boolean) {
    val shimmer = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "splash_bar_shimmer")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_300, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "splash_bar_shimmer_phase",
        )
        value
    }
    val density = LocalDensity.current
    val trackShape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(11.dp)
            .clip(trackShape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.30f), trackShape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                .height(11.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(SplashCyan, SplashViolet, SplashMagenta, SplashAmber),
                    ),
                ),
        )
        // Top specular glass gloss line inside the bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.28f)
                .height(11.dp)
                .graphicsLayer { translationX = (shimmer * 1.4f - 0.2f) * 340f * density.density }
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.62f), Color.Transparent),
                    ),
                ),
        )
    }
}