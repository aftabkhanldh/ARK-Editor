package com.ruakstudio.arkeditor.ui.developer

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.ui.glass.GlassButton
import com.ruakstudio.arkeditor.ui.glass.GlassIconButton
import com.ruakstudio.arkeditor.ui.glass.LiveCanvasHost
import com.ruakstudio.arkeditor.ui.glass.LiquidBadge
import com.ruakstudio.arkeditor.ui.glass.LiquidGlassCard
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import org.json.JSONObject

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

/**
 * Developer showcase, rendered straight over the active Live Canvas Engine.
 *
 * The portrait itself is the untouched asset photo; everything around it is live:
 * a holographic liquid-glass ring with an ambient pulse and a travelling specular
 * sheen, glass badges, an About card and the Digital Ecosystem cards.
 */
@Composable
fun DeveloperScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val theme = LocalArkTheme.current
    val profile = remember { DeveloperProfileLoader.load(context) }
    val photo = remember(profile?.photoAsset) {
        profile?.photoAsset?.let { asset ->
            runCatching { context.assets.open(asset).use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull()
        }
    }

    val spin = if (theme.ambientMotionEnabled) {
        val transition = rememberInfiniteTransition(label = "dev_ring_spin")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Restart),
            label = "dev_ring_spin_phase",
        )
        value
    } else {
        35f
    }
    val pulse = if (theme.ambientMotionEnabled) {
        val transition = rememberInfiniteTransition(label = "dev_ring_pulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2_600, easing = LinearEasing), RepeatMode.Reverse),
            label = "dev_ring_pulse_phase",
        )
        value
    } else {
        0.5f
    }

    LiveCanvasHost(modifier = modifier, theme = theme) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                    Text("Developer", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = theme.spec.text)
                }
            }
            if (profile == null) return@LazyColumn

            // Portrait inside the holographic ring.
            item {
                LiquidGlassCard(contentPadding = PaddingValues(18.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HolographicPortrait(
                            photo = photo,
                            contentDescription = profile.name,
                            spin = spin,
                            pulse = pulse,
                        )
                        Text(profile.name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = theme.spec.text)
                        Text(profile.title, fontFamily = ArkFonts.Body, fontSize = 13.sp, textAlign = TextAlign.Center, color = theme.spec.subtextStrong)
                        LiquidBadge(profile.studio.uppercase(), accent = theme.accent)
                    }
                }
            }

            // Interactive glass badges.
            item {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    profile.badges.forEach { badge ->
                        LiquidBadge(text = badge, accent = theme.accent)
                    }
                }
            }

            item { SectionTitle("About") }
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(profile.about, fontFamily = ArkFonts.Body, fontSize = 13.sp, lineHeight = 20.sp, color = theme.spec.subtextStrong)
                }
            }

            item { SectionTitle("Digital ecosystem") }
            items(profile.ecosystem, key = { it.name }) { entry ->
                val url = entry.url
                LiquidGlassCard(
                    contentPadding = PaddingValues(16.dp),
                    onClick = if (url != null) {
                        { openUrl(context, url) }
                    } else {
                        null
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = theme.spec.text)
                            if (entry.status != null) {
                                LiquidBadge(entry.status, accent = theme.spec.success)
                            } else if (url != null) {
                                Icon(Icons.Rounded.OpenInNew, null, tint = theme.accent, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(entry.description, fontFamily = ArkFonts.Body, fontSize = 12.sp, color = theme.spec.subtext)
                        entry.quote?.let {
                            Text("\"$it\"", fontFamily = ArkFonts.Body, fontStyle = FontStyle.Italic, fontSize = 11.sp, color = theme.accent)
                        }
                    }
                }
            }

            item { SectionTitle("Connect") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    profile.githubUrl?.let { url ->
                        GlassButton("GitHub", { openUrl(context, url) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Code)
                    }
                    val instagram = profile.instagramUrl
                    if (instagram != null && profile.instagramHandle != null) {
                        GlassButton(
                            "Instagram (${profile.instagramHandle})",
                            { openUrl(context, instagram) },
                            Modifier.fillMaxWidth(),
                            icon = Icons.Rounded.Public,
                            primary = false,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Portrait in an animated iridescent / holographic liquid-glass ring.
 * The photo bitmap is drawn untouched inside the ring; only the ring animates.
 */
@Composable
private fun HolographicPortrait(
    photo: androidx.compose.ui.graphics.ImageBitmap?,
    contentDescription: String,
    spin: Float,
    pulse: Float,
) {
    val theme = LocalArkTheme.current
    val ringColors = listOf(theme.accent, theme.spec.secondary, theme.spec.tertiary, theme.accent)
    Box(modifier = Modifier.size(232.dp), contentAlignment = Alignment.Center) {
        // Outer ambient pulse.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val c = Offset(w / 2f, h / 2f)
            val base = w * 0.40f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(theme.accent.copy(alpha = 0.30f + 0.18f * pulse), Color.Transparent),
                    center = c,
                    radius = w * 0.5f,
                ),
                radius = w * 0.5f,
                center = c,
            )
            // Rotating holographic ring.
            val sweep = Brush.sweepGradient(
                colors = listOf(
                    ringColors[0].copy(alpha = 0.95f),
                    ringColors[1].copy(alpha = 0.55f),
                    ringColors[2].copy(alpha = 0.85f),
                    ringColors[3].copy(alpha = 0.95f),
                ),
                center = c,
            )
            rotate(spin, c) {
                drawCircle(sweep, base, c, style = Stroke(width = 5f.dp.toPx()))
            }
            drawCircle(Color.White.copy(alpha = 0.35f + 0.35f * pulse), base + 7f.dp.toPx(), c, style = Stroke(width = 1.4f.dp.toPx()))
            // Travelling specular sheen on the ring.
            val angle = Math.toRadians(spin.toDouble())
            val sx = c.x + kotlin.math.cos(angle).toFloat() * base
            val sy = c.y + kotlin.math.sin(angle).toFloat() * base
            drawCircle(Color.White.copy(alpha = 0.9f), 5f.dp.toPx(), Offset(sx, sy))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(sx, sy),
                    radius = 26f.dp.toPx(),
                ),
                radius = 26f.dp.toPx(),
                center = Offset(sx, sy),
            )
        }
        // The untouched portrait.
        Box(
            modifier = Modifier
                .size(184.dp)
                .clip(CircleShape)
                .background(theme.spec.panelHighest)
                .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        ) {
            if (photo != null) {
                Image(
                    bitmap = photo,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = LocalArkTheme.current.spec.text)
}

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

/** Unused-geometry guard kept for future ring work. */
internal fun ringCornerRadius(size: Size): CornerRadius = CornerRadius(size.minDimension / 2f)