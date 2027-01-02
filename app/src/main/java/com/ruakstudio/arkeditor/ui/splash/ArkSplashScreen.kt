package com.ruakstudio.arkeditor.ui.splash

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
 * Live liquid-glass splash.
 *
 * The 9:16 brand artwork is the backdrop; everything below the logo is live:
 *  - a glowing waveform / timeline pulse that breathes across the lower third
 *  - a specular light sweep that travels across the prism logo
 *  - a smooth animated loading bar driven by real startup progress
 *  - a frosted credit pill that eases in with the exact brand credits
 *
 * The screen is held for at least 3.2 s by [com.ruakstudio.arkeditor.MainActivity];
 * `reduceMotion` freezes every layer to a static frame for reduced-motion users.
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
        animationSpec = tween(durationMillis = 420),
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
                animation = tween(durationMillis = 2_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "splash_sweep_phase",
        )
        value
    }
    val waveTime = if (reduceMotion) {
        0.8f
    } else {
        val transition = rememberInfiniteTransition(label = "splash_wave")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 40f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "splash_wave_time",
        )
        value
    }

    var pillVisible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            pillVisible = true
        } else {
            delay(520)
            pillVisible = true
        }
    }
    val pillAlpha by animateFloatAsState(
        targetValue = if (pillVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 620),
        label = "splash_pill_alpha",
    )
    val pillOffset by animateFloatAsState(
        targetValue = if (pillVisible) 0f else 26f,
        animationSpec = tween(durationMillis = 620),
        label = "splash_pill_offset",
    )

    Box(modifier = modifier.fillMaxSize().background(SplashDeep)) {
        Image(
            painter = painterResource(R.drawable.ark_splash_nextgen),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Frosted scrim over the lower half: hides the artwork's baked bar/credits so
        // the live progress bar and credit pill are the only ones on screen.
        // Stops are fractions of the height, so the fade lands in the same place on
        // 16:9, 20:9 and 21:9 screens alike.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.44f to Color.Transparent,
                        0.60f to SplashDeep,
                        1.00f to SplashDeep,
                    ),
                ),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Specular sweep across the prism logo band.
            val bandCenter = w * (-0.25f + 1.5f * sweepPhase)
            val bandHalf = w * 0.16f
            val slant = h * 0.06f
            val sweep = Path().apply {
                moveTo(bandCenter - bandHalf, h * 0.08f)
                lineTo(bandCenter + bandHalf, h * 0.08f)
                lineTo(bandCenter + bandHalf + slant, h * 0.60f)
                lineTo(bandCenter - bandHalf + slant, h * 0.60f)
                close()
            }
            drawPath(
                path = sweep,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent,
                    ),
                    startX = bandCenter - bandHalf,
                    endX = bandCenter + bandHalf,
                ),
            )

            // Glowing waveform / timeline pulse just above the live control block.
            val baseY = h * 0.60f
            val bars = 46
            val barW = w / bars
            drawLine(
                color = SplashViolet.copy(alpha = 0.35f),
                start = Offset(w * 0.06f, baseY),
                end = Offset(w * 0.94f, baseY),
                strokeWidth = 1.4f.dp.toPx(),
            )
            for (i in 0 until bars) {
                val seed = i * 0.55f
                val amp = abs(sin(seed * 1.7f + waveTime * 0.9f) * cos(seed * 0.6f - waveTime * 0.5f))
                val barH = h * 0.055f * (0.18f + amp)
                val color = when (i % 4) {
                    0 -> SplashCyan
                    1 -> SplashViolet
                    2 -> SplashMagenta
                    else -> SplashAmber
                }
                drawRoundRect(
                    color = color.copy(alpha = 0.55f),
                    topLeft = Offset(i * barW + barW * 0.28f, baseY - barH),
                    size = Size(barW * 0.44f, barH),
                    cornerRadius = CornerRadius(barW * 0.22f, barW * 0.22f),
                )
            }
            // Travelling playhead glow along the waveform.
            val headX = w * (0.08f + 0.84f * ((waveTime * 0.08f) % 1f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), SplashCyan.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(headX, baseY),
                    radius = w * 0.10f,
                ),
                center = Offset(headX, baseY),
                radius = w * 0.10f,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.8f),
                start = Offset(headX, baseY - h * 0.07f),
                end = Offset(headX, baseY + h * 0.02f),
                strokeWidth = 2f.dp.toPx(),
            )

            // Slow drifting dust so the frame never feels frozen.
            for (i in 0 until 22) {
                val seed = i * 1.13f
                val x = w * ((seed * 0.29f + waveTime * 0.004f) % 1f)
                val y = h * (0.10f + 0.55f * ((seed * 0.61f) % 1f))
                val twinkle = 0.18f + 0.32f * abs(sin(waveTime * 0.7f + seed))
                drawCircle(Color.White.copy(alpha = twinkle), (1f + (i % 3) * 0.6f).dp.toPx(), Offset(x, y))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))

            Text(
                text = "Initializing Live Engine… ${(animatedProgress * 100).toInt()}%",
                fontFamily = ArkFonts.Body,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = SplashInk.copy(alpha = 0.86f),
            )
            Spacer(Modifier.height(12.dp))
            SplashProgressBar(progress = animatedProgress, reduceMotion = reduceMotion)
            Spacer(Modifier.height(22.dp))

            // Frosted credit pill — exact brand/legal copy.
            val pillShape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = pillAlpha
                        translationY = pillOffset.dp.toPx()
                    }
                    .clip(pillShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f)),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.28f), pillShape)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Presented by",
                    fontFamily = ArkFonts.Body,
                    fontSize = 12.sp,
                    color = SplashInk.copy(alpha = 0.72f),
                )
                Text(
                    text = "RUAK STUDIO",
                    fontFamily = ArkFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 1.2.sp,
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
                    color = SplashInk.copy(alpha = 0.66f),
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** Glass loading bar with a travelling shimmer; static when motion is reduced. */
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
                animation = tween(durationMillis = 1_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "splash_bar_shimmer_phase",
        )
        value
    }
    val density = LocalDensity.current
    val trackShape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(trackShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), trackShape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                .height(10.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(SplashCyan, SplashViolet, SplashMagenta, SplashAmber),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.28f)
                .height(10.dp)
                .graphicsLayer { translationX = (shimmer * 1.4f - 0.2f) * 340f * density.density }
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                    ),
                ),
        )
    }
}