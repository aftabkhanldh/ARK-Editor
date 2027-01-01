package com.ruakstudio.arkeditor.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import kotlinx.coroutines.launch

private val Ink = Color(0xFF211C45)
private val Violet = Color(0xFF5B46E8)

/** Light liquid-glass splash: the two strokes of the "A" join, play pops, ARK types in. */
@Composable
fun ArkSplashScreen(
    startupProgress: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val start = if (reduceMotion) 1f else 0f
    val strokes = remember { Animatable(start) }
    val play = remember { Animatable(start) }
    val letters = remember { Animatable(start) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        launch { strokes.animateTo(1f, tween(600)) }
        launch { play.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
        letters.animateTo(1f, tween(900, delayMillis = 100))
    }
    val progress by animateFloatAsState(startupProgress.coerceIn(0f, 1f), tween(300), label = "splash_progress")

    Box(modifier = modifier.fillMaxSize().background(Color(0xFFEDEBFA))) {
        Image(
            painter = painterResource(R.drawable.ark_splash_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            val tile = RoundedCornerShape(48.dp)
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .clip(tile)
                    .background(Color.White.copy(alpha = 0.55f))
                    .border(2.dp, Color.White, tile),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    // Same 724-unit tile geometry as the brand artwork.
                    val u = size.width / 724f
                    fun p(x: Float, y: Float) = Offset((x - 150f) * u, (y - 150f) * u)
                    val slide = (1f - strokes.value) * 220f * u
                    drawLine(
                        brush = Brush.verticalGradient(listOf(Color(0xFFA996FF), Violet)),
                        start = p(292f, 742f) + Offset(-slide, slide),
                        end = p(512f, 282f) + Offset(-slide, slide),
                        strokeWidth = 128f * u,
                        cap = StrokeCap.Round,
                        alpha = strokes.value,
                    )
                    drawLine(
                        brush = Brush.verticalGradient(listOf(Color(0xFF7FE3DE), Color(0xFF249DB4))),
                        start = p(512f, 282f) + Offset(slide, -slide),
                        end = p(732f, 742f) + Offset(slide, -slide),
                        strokeWidth = 128f * u,
                        cap = StrokeCap.Round,
                        alpha = strokes.value,
                    )
                    val tri = Path().apply {
                        val a = p(448f, 551f)
                        val b = p(600f, 640f)
                        val c = p(448f, 729f)
                        moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
                    }
                    scale(scale = play.value, pivot = p(500f, 640f)) {
                        drawPath(tri, Brush.linearGradient(listOf(Color(0xFFFFB6CF), Color(0xFFB98CFF))))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Row {
                "ARK".forEachIndexed { i, ch ->
                    val t = (letters.value * 3f - i).coerceIn(0f, 1f)
                    Text(
                        text = ch.toString(),
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 52.sp,
                        letterSpacing = 3.sp,
                        color = Ink,
                        modifier = Modifier.graphicsLayer { alpha = t; translationY = (1f - t) * 30f },
                    )
                }
            }
            Text("EDITOR", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = 8.sp, color = Violet)
            Spacer(Modifier.height(36.dp))
            Box(
                Modifier.fillMaxWidth(0.72f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.8f)),
            ) {
                Box(
                    Modifier.fillMaxWidth(progress).fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(Color(0xFFA996FF), Violet))),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("Loading your studio… ${(progress * 100).toInt()}%", fontFamily = ArkFonts.Body, fontSize = 12.sp, color = Ink.copy(alpha = 0.75f))
            Spacer(Modifier.weight(1f))
            val card = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(card)
                    .background(Color.White.copy(alpha = 0.6f))
                    .border(1.dp, Color.White, card)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text("Presented by", fontFamily = ArkFonts.Body, fontSize = 12.sp, color = Ink.copy(alpha = 0.7f))
                Text("RUAK STUDIO", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.sp, color = Violet)
                Text("Developed by Aftab Khan", fontFamily = ArkFonts.Body, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Ink)
                Text("ARK Editor\u2122 \u00A9 2027 Ruak Studio", fontFamily = ArkFonts.Body, fontSize = 11.sp, color = Ink.copy(alpha = 0.65f))
            }
        }
    }
}
