package com.ruakstudio.arkeditor.ui.developer

import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.aspectRatio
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
    val phase = if (theme.ambientMotionEnabled) {
        val transition = rememberInfiniteTransition(label = "dev_glow")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3_200, easing = LinearEasing), RepeatMode.Reverse),
            label = "dev_glow_phase",
        )
        value
    } else 0.5f

    Box(modifier = modifier.fillMaxSize()) {
        ArkAuroraBackground(theme = theme)
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                    Text("Developer", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = theme.spec.text)
                }
            }
            if (profile == null) return@LazyColumn

            item {
                val shape = RoundedCornerShape(30.dp)
                GlassSurface(modifier = Modifier.fillMaxWidth(), shape = shape, contentPadding = PaddingValues(12.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (photo != null) {
                            val inner = RoundedCornerShape(22.dp)
                            Image(
                                bitmap = photo,
                                contentDescription = profile.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(inner)
                                    .border(
                                        3.dp,
                                        Brush.linearGradient(
                                            listOf(theme.accent, theme.spec.secondary, theme.spec.tertiary),
                                            start = Offset(900f * phase, 0f),
                                            end = Offset(900f * (1f - phase), 900f),
                                        ),
                                        inner,
                                    ),
                            )
                        }
                        Text(profile.name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = theme.spec.text)
                        Text(profile.title, fontFamily = ArkFonts.Body, fontSize = 13.sp, textAlign = TextAlign.Center, color = theme.spec.subtextStrong)
                        Text(profile.studio, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = theme.accent)
                    }
                }
            }
            item {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    profile.badges.forEach { badge ->
                        GlassSurface(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                badge,
                                fontFamily = ArkFonts.Display,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                color = theme.accent,
                            )
                        }
                    }
                }
            }
            item { SectionTitle("About") }
            item {
                GlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Text(profile.about, fontFamily = ArkFonts.Body, fontSize = 13.sp, lineHeight = 20.sp, color = theme.spec.subtextStrong)
                }
            }
            item { SectionTitle("Projects") }
            items(profile.ecosystem, key = { it.name }) { entry ->
                val url = entry.url
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { if (url != null) it.arkPressable(label = "Open ${entry.name}") { openUrl(context, url) } else it },
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = theme.spec.text)
                            if (entry.status != null) {
                                Text(entry.status, fontFamily = ArkFonts.Body, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = theme.spec.success)
                            } else if (url != null) {
                                Icon(Icons.Rounded.OpenInNew, null, tint = theme.accent, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(entry.description, fontFamily = ArkFonts.Body, fontSize = 12.sp, color = theme.spec.subtext)
                        entry.quote?.let { Text("\"$it\"", fontFamily = ArkFonts.Body, fontStyle = FontStyle.Italic, fontSize = 11.sp, color = theme.accent) }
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
                        GlassButton("Instagram (${profile.instagramHandle})", { openUrl(context, instagram) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Public, primary = false)
                    }
                }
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
