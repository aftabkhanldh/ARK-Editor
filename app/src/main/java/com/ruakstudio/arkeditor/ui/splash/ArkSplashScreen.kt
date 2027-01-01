package com.ruakstudio.arkeditor.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import kotlinx.coroutines.launch

/**
 * Animated Compose splash matching `brand/splash/splash_preview_1080x2400.png`
 * using real Compose typography, three-segment progress bar, and glass credit
 * badge layered over `ark_splash_background` and `ark_mark_transparent`.
 */
@Composable
fun ArkSplashScreen(
    startupProgress: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val hullProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val playheadProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val sailProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val textAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            hullProgress.snapTo(1f)
            playheadProgress.snapTo(1f)
            sailProgress.snapTo(1f)
            textAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        val easing = CubicBezierEasing(0.18f, 0.9f, 0.24f, 1f)
        launch {
            hullProgress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = easing))
        }
        launch {
            playheadProgress.animateTo(
                1f,
                animationSpec = tween(durationMillis = 620, delayMillis = 120, easing = FastOutSlowInEasing),
            )
        }
        launch {
            sailProgress.animateTo(
                1f,
                animationSpec = tween(durationMillis = 560, delayMillis = 220, easing = easing),
            )
        }
        launch {
            textAlpha.animateTo(
                1f,
                animationSpec = tween(durationMillis = 420, delayMillis = 240, easing = FastOutSlowInEasing),
            )
        }
    }

    val gold = Color(0xFFFFD08A)
    val cyan = Color(0xFF46D6FF)
    val royalBlue = Color(0xFF4E74FF)
    val clampedProgress = startupProgress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = "ARK Editor loading" },
    ) {
        Image(
            painter = painterResource(R.drawable.ark_splash_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(1.15f))

            // Layered brand mark: hull glides up, playhead sweeps down, sail glides in.
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                val markPainter = painterResource(R.drawable.ark_mark_transparent)
                // Hull segment (bottom ~38%)
                Image(
                    painter = markPainter,
                    contentDescription = "ARK Editor logo mark",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = hullProgress.value
                            translationY = (1f - hullProgress.value) * 34f
                        }
                        .drawWithContent {
                            clipRect(top = size.height * 0.60f) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
                // Vertical mast / playhead strip (x ~33% to 45%)
                Image(
                    painter = markPainter,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = (playheadProgress.value * 1.2f).coerceIn(0f, 1f)
                        }
                        .drawWithContent {
                            clipRect(
                                left = size.width * 0.30f,
                                right = size.width * 0.45f,
                                bottom = size.height * playheadProgress.value,
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
                // Sail segment (upper-right play triangle)
                Image(
                    painter = markPainter,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = sailProgress.value
                            translationX = (1f - sailProgress.value) * 28f
                            translationY = (1f - sailProgress.value) * -14f
                        }
                        .drawWithContent {
                            clipRect(
                                left = size.width * 0.43f,
                                bottom = size.height * 0.60f,
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
                // Sweeping light glint along the playhead while loading.
                if (!reduceMotion && playheadProgress.value > 0.05f && playheadProgress.value < 0.98f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val x = size.width * 0.40f
                        val y = size.height * playheadProgress.value
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(gold.copy(alpha = 0.85f), Color.Transparent),
                                center = Offset(x, y),
                                radius = 26f,
                            ),
                            radius = 26f,
                            center = Offset(x, y),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = (1f - textAlpha.value) * 14f
                },
            ) {
                Text(
                    text = "ARK",
                    fontFamily = ArkFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 46.sp,
                    letterSpacing = 3.sp,
                    color = Color.White,
                )
                Text(
                    text = "EDITOR",
                    fontFamily = ArkFonts.Display,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    letterSpacing = 6.sp,
                    color = gold,
                )
            }

            Spacer(modifier = Modifier.height(34.dp))

            // Three-segment progress bar matching the brand splash preview.
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value },
            ) {
                val segColors = listOf(cyan, royalBlue, Color.White)
                segColors.forEachIndexed { index, color ->
                    val segFill = ((clampedProgress * 3f) - index).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.22f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = segFill)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(color),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Frosted liquid-glass studio credit badge.
            val cardShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .graphicsLayer {
                        alpha = textAlpha.value
                        translationY = (1f - textAlpha.value) * 18f
                    }
                    .clip(cardShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.20f),
                                Color(0xFF9C3A6B).copy(alpha = 0.26f),
                                Color(0xFFD66A36).copy(alpha = 0.24f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.16f),
                            ),
                        ),
                        shape = cardShape,
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Presented by",
                        fontFamily = ArkFonts.Body,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.84f),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "RUAK STUDIO",
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 1.2.sp,
                        color = gold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Developed by Aftab Khan",
                        fontFamily = ArkFonts.Body,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ARK Editor\u2122 \u00A9 2027 Ruak Studio",
                        fontFamily = ArkFonts.Body,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = Color.White.copy(alpha = 0.68f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
