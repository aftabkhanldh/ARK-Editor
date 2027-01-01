package com.ruakstudio.arkeditor.ui.developer

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.ui.glass.ArkAuroraBackground
import com.ruakstudio.arkeditor.ui.glass.GlassButton
import com.ruakstudio.arkeditor.ui.glass.GlassIconButton
import com.ruakstudio.arkeditor.ui.glass.GlassSurface
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class EcosystemEntry(
    val name: String,
    val url: String?,
    val quote: String?,
    val description: String,
    val status: String?,
)

data class DeveloperProfile(
    val name: String,
    val studio: String,
    val title: String,
    val badges: List<String>,
    val about: String,
    val photoAsset: String,
    val githubUrl: String?,
    val instagramHandle: String?,
    val instagramUrl: String?,
    val ecosystem: List<EcosystemEntry>,
)

object DeveloperProfileLoader {
    fun load(context: Context): DeveloperProfile? = runCatching {
        val raw = context.assets.open("developer/developer.json").bufferedReader().use { it.readText() }
        val j = JSONObject(raw)
        val badgesArr = j.optJSONArray("badges")
        val badges = buildList {
            if (badgesArr != null) {
                for (i in 0 until badgesArr.length()) add(badgesArr.getString(i))
            }
        }
        val ecoArr = j.optJSONArray("ecosystem")
        val eco = buildList {
            if (ecoArr != null) {
                for (i in 0 until ecoArr.length()) {
                    val e = ecoArr.getJSONObject(i)
                    add(
                        EcosystemEntry(
                            name = e.getString("name"),
                            url = e.optString("url").takeIf { it.isNotBlank() && it != "null" },
                            quote = e.optString("quote").takeIf { it.isNotBlank() && it != "null" },
                            description = e.optString("description", ""),
                            status = e.optString("status").takeIf { it.isNotBlank() && it != "null" },
                        ),
                    )
                }
            }
        }
        val ig = j.optJSONObject("instagram")
        DeveloperProfile(
            name = j.getString("name"),
            studio = j.optString("studio", "Ruak Studio"),
            title = j.optString("title", ""),
            badges = badges,
            about = j.optString("about", ""),
            photoAsset = "developer/${j.optString("photo", "profile.jpg")}",
            githubUrl = j.optString("github").takeIf { it.isNotBlank() && it != "null" },
            instagramHandle = ig?.optString("handle")?.takeIf { it.isNotBlank() && it != "null" },
            instagramUrl = ig?.optString("url")?.takeIf { it.isNotBlank() && it != "null" },
            ecosystem = eco,
        )
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val theme = LocalArkTheme.current
    val profile = remember { DeveloperProfileLoader.load(context) }
    val photoBitmap = remember(profile?.photoAsset) {
        profile?.photoAsset?.let { asset ->
            runCatching {
                context.assets.open(asset).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
            }.getOrNull()
        }
    }

    val animateAmbient = theme.ambientMotionEnabled
    val borderPhase = if (animateAmbient) {
        val transition = rememberInfiniteTransition(label = "dev_border_sweep")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(4_800, easing = LinearEasing), RepeatMode.Restart),
            label = "dev_sweep",
        )
        value
    } else 0.8f

    val pulseAlpha = if (animateAmbient) {
        val transition = rememberInfiniteTransition(label = "active_pulse")
        val value by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_100, easing = LinearEasing), RepeatMode.Reverse),
            label = "pulse",
        )
        value
    } else 1f

    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    Box(modifier = modifier.fillMaxSize()) {
        ArkAuroraBackground(theme = theme)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                    Text(
                        text = "Developer",
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = theme.spec.text,
                    )
                }
            }

            if (profile != null) {
                // Hero Glass Card with animated light sweep running around its border
                item {
                    val corner = 24.dp
                    val cornerPx = with(androidx.compose.ui.platform.LocalDensity.current) { corner.toPx() }
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithContent {
                                drawContent()
                                val sx = size.width * (0.5f + 0.5f * cos(borderPhase))
                                val sy = size.height * (0.5f + 0.5f * sin(borderPhase))
                                drawRoundRect(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            theme.accent.copy(alpha = 0.85f),
                                            theme.spec.secondary.copy(alpha = 0.7f),
                                            Color.Transparent,
                                        ),
                                        center = androidx.compose.ui.geometry.Offset(sx * 0.5f + size.width * 0.25f, sy * 0.5f + size.height * 0.25f),
                                    ),
                                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                                    style = Stroke(width = 2.5f),
                                )
                            },
                        shape = RoundedCornerShape(corner),
                        elevation = 16.dp,
                        contentPadding = PaddingValues(20.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (photoBitmap != null) {
                                Image(
                                    bitmap = photoBitmap,
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(124.dp)
                                        .pointerInput(animateAmbient) {
                                            if (!animateAmbient) return@pointerInput
                                            detectDragGestures(
                                                onDragEnd = { tiltX = 0f; tiltY = 0f },
                                                onDragCancel = { tiltX = 0f; tiltY = 0f },
                                            ) { change, drag ->
                                                change.consume()
                                                tiltY = (tiltY + drag.x * 0.08f).coerceIn(-8f, 8f)
                                                tiltX = (tiltX - drag.y * 0.08f).coerceIn(-8f, 8f)
                                            }
                                        }
                                        .graphicsLayer {
                                            rotationX = if (animateAmbient) tiltX else 0f
                                            rotationY = if (animateAmbient) tiltY else 0f
                                            cameraDistance = 14f * density
                                        }
                                        .clip(CircleShape)
                                        .border(2.dp, theme.accent, CircleShape),
                                )
                            }
                            Text(
                                text = profile.name,
                                fontFamily = ArkFonts.Display,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = theme.spec.text,
                            )
                            Text(
                                text = profile.title,
                                fontFamily = ArkFonts.Body,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                color = theme.spec.subtextStrong,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                profile.badges.forEach { badge ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(theme.accent.copy(alpha = 0.20f))
                                            .border(1.dp, theme.accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    ) {
                                        Text(badge, fontFamily = ArkFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = theme.accent)
                                    }
                                }
                            }
                        }
                    }
                }

                // About text
                item {
                    GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("About", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = theme.spec.text)
                            Text(profile.about, fontFamily = ArkFonts.Body, fontSize = 13.sp, lineHeight = 20.sp, color = theme.spec.subtextStrong)
                        }
                    }
                }

                // Digital Ecosystem header
                item {
                    Text(
                        text = "Digital Ecosystem",
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = theme.spec.text,
                    )
                }

                itemsIndexed(profile.ecosystem, key = { _, e -> e.name }) { index, entry ->
                    val entrance = remember { Animatable(if (theme.motionEnabled) 0f else 1f) }
                    LaunchedEffect(theme.motionEnabled) {
                        if (!theme.motionEnabled) {
                            entrance.snapTo(1f)
                        } else {
                            delay(index * 55L)
                            entrance.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 320f))
                        }
                    }
                    val clickable = entry.url != null
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = entrance.value
                                translationY = (1f - entrance.value) * 26f
                            }
                            .let { base ->
                                if (clickable) base.arkPressable(label = "Open ${entry.name}") {
                                    openUrl(context, entry.url!!)
                                } else base
                            },
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(entry.name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = theme.spec.text)
                                when {
                                    entry.status != null -> {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(theme.spec.success.copy(alpha = 0.18f * pulseAlpha))
                                                .border(1.dp, theme.spec.success.copy(alpha = 0.65f * pulseAlpha), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(theme.spec.success.copy(alpha = pulseAlpha)),
                                            )
                                            Text(entry.status, fontFamily = ArkFonts.Body, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = theme.spec.success)
                                        }
                                    }
                                    clickable -> Icon(Icons.Rounded.OpenInNew, null, tint = theme.accent, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(entry.description, fontFamily = ArkFonts.Body, fontSize = 12.sp, color = theme.spec.subtext)
                            if (entry.quote != null) {
                                Text(
                                    text = "\"${entry.quote}\"",
                                    fontFamily = ArkFonts.Body,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 11.sp,
                                    color = theme.accent,
                                )
                            }
                        }
                    }
                }

                // GitHub & Instagram (only shown when URL exists in developer.json; YouTube/X/Email stay hidden)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (profile.githubUrl != null) {
                            GlassButton(
                                text = "GitHub",
                                icon = Icons.Rounded.Code,
                                onClick = { openUrl(context, profile.githubUrl) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (profile.instagramUrl != null && profile.instagramHandle != null) {
                            GlassButton(
                                text = "Instagram (${profile.instagramHandle})",
                                icon = Icons.Rounded.Public,
                                primary = false,
                                onClick = { openUrl(context, profile.instagramUrl) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                item {
                    GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = "ARK Editor v1.0.0 — Developed by ${profile.name}, ${profile.studio}.",
                            fontFamily = ArkFonts.Body,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            color = theme.spec.subtextStrong,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
