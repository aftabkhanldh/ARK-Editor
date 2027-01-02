package com.ruakstudio.arkeditor.ui.templates

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ruakstudio.arkeditor.engine.ArkBuiltInTemplate
import com.ruakstudio.arkeditor.engine.ArkTemplateLibrary
import com.ruakstudio.arkeditor.engine.ProjectAutoSave
import com.ruakstudio.arkeditor.engine.db.ProjectDao
import com.ruakstudio.arkeditor.model.AspectRatio
import com.ruakstudio.arkeditor.ui.glass.GlassIconButton
import com.ruakstudio.arkeditor.ui.glass.LiquidBadge
import com.ruakstudio.arkeditor.ui.glass.LiquidGlassCard
import com.ruakstudio.arkeditor.ui.glass.LiquidPill
import com.ruakstudio.arkeditor.ui.glass.LiquidSegmented
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private enum class TemplateTab(val label: String) {
    VIDEO("Video & Reels"),
    PRESETS("Intro Blur & Looks"),
    TRANSITIONS("Transitions"),
}

/**
 * Templates hub with three sub-tabs:
 *  1. Video & Reel Templates — the offline JSON template library, with distinct
 *     category icons and a motion badge instead of identical stacked squares.
 *  2. Intro Blur & Look Presets — Dot-Dot / Halftone blur-in starters and looks.
 *  3. Transitions — whip pan, zoom blur, flash cut, glitch slice, dissolve,
 *     light leak and film burn, each wired straight into the editor pipeline.
 *
 * Every card in tabs 2 and 3 builds a real project through
 * [ArkTemplateLibrary.buildProjectFromTemplate] and opens it in the editor.
 */
@Composable
fun TemplatesScreen(
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    projectDao: ProjectDao,
    projectAutoSave: ProjectAutoSave,
    onOpenProject: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val theme = LocalArkTheme.current
    val scope = rememberCoroutineScope()
    val templates = remember { ArkTemplateLibrary.load(context) }
    val categories = remember(templates) { listOf("All", "Favorites") + templates.map { it.category }.distinct() }
    var tab by remember { mutableStateOf(TemplateTab.VIDEO) }
    var selectedCategory by remember { mutableStateOf("All") }
    var previewTemplate by remember { mutableStateOf<ArkBuiltInTemplate?>(null) }
    var pendingTemplate by remember { mutableStateOf<ArkBuiltInTemplate?>(null) }
    var building by remember { mutableStateOf(false) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12),
    ) { uris: List<Uri> ->
        val tpl = pendingTemplate
        pendingTemplate = null
        if (tpl == null || uris.isEmpty()) return@rememberLauncherForActivityResult
        building = true
        scope.launch {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val (project, state) = ArkTemplateLibrary.buildProjectFromTemplate(context, tpl, uris)
                    projectDao.insertProject(project)
                    projectAutoSave.saveNow(project.id, state)
                    project.id
                }
            }
            building = false
            result.onSuccess { id -> onOpenProject(id) }.onFailure { err ->
                Toast.makeText(context, "Could not create template project: ${err.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    fun startWith(template: ArkBuiltInTemplate) {
        previewTemplate = null
        pendingTemplate = template
        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
    }

    val filtered = remember(templates, selectedCategory, favoriteIds) {
        templates.filter { tpl ->
            when (selectedCategory) {
                "All" -> true
                "Favorites" -> tpl.id in favoriteIds
                else -> tpl.category == selectedCategory
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Templates", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = theme.spec.text)
                Text(
                    "Reel templates, intro blur presets and transitions — pick your clips and open straight in the editor.",
                    fontFamily = ArkFonts.Body,
                    fontSize = 13.sp,
                    color = theme.spec.subtext,
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            LiquidSegmented(
                options = TemplateTab.entries.toList(),
                selected = tab,
                label = { it.label },
                onSelect = { tab = it },
            )
        }

        if (tab == TemplateTab.VIDEO) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { cat ->
                        com.ruakstudio.arkeditor.ui.glass.GlassChip(
                            label = cat,
                            selected = selectedCategory == cat,
                            icon = if (cat == "Favorites") Icons.Rounded.Favorite else null,
                            onClick = { selectedCategory = cat },
                        )
                    }
                }
            }
            items(filtered, key = { it.id }) { tpl ->
                TemplateCard(
                    template = tpl,
                    isFavorite = tpl.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(tpl.id) },
                    onClick = { previewTemplate = tpl },
                )
            }
        }

        if (tab == TemplateTab.PRESETS) {
            items(IntroPresetLibrary.all, key = { it.id }) { preset ->
                PresetCard(
                    name = preset.name,
                    tagline = preset.tagline,
                    badge = "Intro look",
                    onUse = { startWith(preset.toTemplate()) },
                ) {
                    PresetGlyphCanvas(glyph = preset.glyph, accent = theme.accent, secondary = theme.spec.secondary)
                }
            }
        }

        if (tab == TemplateTab.TRANSITIONS) {
            items(TransitionPresetLibrary.all, key = { it.id }) { transition ->
                PresetCard(
                    name = transition.name,
                    tagline = transition.tagline,
                    badge = "${transition.durationMs} ms",
                    onUse = { startWith(transition.toTemplate()) },
                ) {
                    TransitionGlyphCanvas(glyph = transition.glyph, accent = theme.accent, secondary = theme.spec.tertiary)
                }
            }
        }
    }

    previewTemplate?.let { tpl ->
        Dialog(
            onDismissRequest = { previewTemplate = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                contentPadding = PaddingValues(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = theme.spec.text)
                            Text(
                                text = "${tpl.category} • ${if (tpl.aspectRatio == AspectRatio.RATIO_9_16) "9:16" else "16:9"} • ${tpl.slots.size} clips • ${tpl.totalDurationMs / 1000}s",
                                fontFamily = ArkFonts.Body,
                                fontSize = 12.sp,
                                color = theme.accent,
                            )
                        }
                        GlassIconButton(Icons.Rounded.Close, "Close", onClick = { previewTemplate = null })
                    }

                    Text(tpl.description, fontFamily = ArkFonts.Body, fontSize = 13.sp, color = theme.spec.subtextStrong)

                    LiquidGlassCard(
                        tint = theme.spec.backgroundDeep.copy(alpha = 0.72f),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Included in timeline:", fontFamily = ArkFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = theme.spec.text)
                            Text("• Transition: ${tpl.transitionType.displayName} (${tpl.transitionDurationMs} ms)", fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtextStrong)
                            tpl.effectType?.let { ef ->
                                Text("• GPU Effect: ${ef.displayName}", fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtextStrong)
                            }
                            Text("• Editable titles: ${tpl.texts.joinToString(" / ") { "\"${it.text}\"" }}", fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtextStrong)
                            Text("• Short clips loop automatically; longer clips trim to fit each slot.", fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtext)
                        }
                    }

                    LiquidPill(
                        text = if (building) "Building…" else "Use template",
                        icon = Icons.Rounded.PlayArrow,
                        enabled = !building,
                        onClick = { startWith(tpl) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: ArkBuiltInTemplate,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    val theme = LocalArkTheme.current
    val gradient = remember(template.category, theme.spec.preset) {
        when (template.category) {
            "Reels" -> listOf(theme.spec.auroraA, theme.spec.auroraC)
            "Cinematic" -> listOf(theme.spec.auroraB, Color(0xFF101B3B))
            "Celebration" -> listOf(theme.spec.auroraD, theme.spec.auroraC)
            "Business" -> listOf(theme.spec.auroraB, theme.spec.auroraA)
            else -> listOf(theme.spec.auroraA, theme.spec.auroraD)
        }
    }
    val categoryIcon = templateCategoryIcon(template.category)
    val motionBadge = template.motionBadge()

    LiquidGlassCard(
        modifier = Modifier.arkPressable(label = "Preview ${template.name}", onClick = onClick),
        contentPadding = PaddingValues(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (template.aspectRatio == AspectRatio.RATIO_9_16) 0.85f else 1.45f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(gradient.map { it.copy(alpha = 0.72f) })),
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(34.dp).align(Alignment.Center),
                )
                LiquidBadge(
                    text = motionBadge,
                    accent = Color.White,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = template.texts.firstOrNull()?.text.orEmpty(),
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(template.name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = theme.spec.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${template.category} • ${template.totalDurationMs / 1000}s", fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtext)
                }
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite template",
                    tint = if (isFavorite) theme.accent else theme.spec.subtext,
                    modifier = Modifier.size(22.dp).arkPressable(label = "Favorite ${template.name}", onClick = onToggleFavorite),
                )
            }
        }
    }
}

@Composable
private fun PresetCard(
    name: String,
    tagline: String,
    badge: String,
    onUse: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val theme = LocalArkTheme.current
    LiquidGlassCard(contentPadding = PaddingValues(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(theme.spec.backgroundDeep),
            ) {
                preview()
                LiquidBadge(text = badge, accent = theme.accent, modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
            }
            Text(name, fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = theme.spec.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tagline, fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtext, maxLines = 2, overflow = TextOverflow.Ellipsis)
            LiquidPill(
                text = "Use in editor",
                icon = Icons.Rounded.PlayArrow,
                primary = false,
                onClick = onUse,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun templateCategoryIcon(category: String): ImageVector = when (category) {
    "Reels" -> Icons.Rounded.Movie
    "Cinematic" -> Icons.Rounded.MovieFilter
    "Celebration" -> Icons.Rounded.Celebration
    "Business" -> Icons.Rounded.Work
    "Travel" -> Icons.Rounded.Flight
    "Fitness" -> Icons.Rounded.FitnessCenter
    "Vlog" -> Icons.Rounded.Videocam
    else -> Icons.Rounded.AutoAwesomeMotion
}

/** Short motion badge so cards read as different edits, not identical tiles. */
private fun ArkBuiltInTemplate.motionBadge(): String = when {
    effectType != null -> "${effectType!!.displayName} FX"
    transitionType != com.ruakstudio.arkeditor.model.TransitionType.DISSOLVE -> transitionType.displayName
    texts.isNotEmpty() -> "Titled cut"
    else -> "Clean cut"
}

/** Animated preview glyph for an intro / look preset. */
@Composable
private fun PresetGlyphCanvas(glyph: PresetGlyph, accent: Color, secondary: Color) {
    val theme = LocalArkTheme.current
    val phase = if (theme.ambientMotionEnabled) {
        val transition = rememberInfiniteTransition(label = "preset_glyph_$glyph")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2_800, easing = LinearEasing), RepeatMode.Reverse),
            label = "preset_glyph_phase_$glyph",
        )
        value
    } else {
        0.5f
    }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (glyph) {
            PresetGlyph.DOT_BLUR, PresetGlyph.HALFTONE -> {
                val cell = w / 9f
                for (row in 0 until 9) {
                    for (col in 0 until 9) {
                        val seed = (row * 9 + col) * 0.37f
                        val resolve = (phase * 1.4f - (row + col) * 0.06f).coerceIn(0f, 1f)
                        val radius = cell * (0.46f - 0.34f * resolve)
                        val color = if ((row + col) % 3 == 0) secondary else accent
                        drawCircle(
                            color = color.copy(alpha = 0.25f + 0.6f * resolve),
                            radius = radius,
                            center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
                        )
                        if (glyph == PresetGlyph.HALFTONE && seed > 0f) {
                            drawCircle(Color.White.copy(alpha = 0.10f * resolve), radius * 0.4f, Offset((col + 0.5f) * cell, (row + 0.5f) * cell))
                        }
                    }
                }
            }
            PresetGlyph.LENS_BLUR -> {
                for (ring in 1..5) {
                    val spread = (ring / 5f) * (1f - phase * 0.75f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.5f * (1f - spread)), Color.Transparent),
                            center = Offset(w / 2f, h / 2f),
                            radius = w * 0.5f,
                        ),
                        radius = w * 0.16f * ring,
                        center = Offset(w / 2f, h / 2f),
                    )
                }
                drawCircle(Color.White.copy(alpha = 0.75f * phase), w * 0.05f, Offset(w / 2f, h / 2f))
            }
            PresetGlyph.WARM_SUN -> {
                val sun = Offset(w * 0.5f, h * (0.62f - 0.18f * phase))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD9A0).copy(alpha = 0.95f), Color(0xFFFF9A4D).copy(alpha = 0.35f), Color.Transparent),
                        center = sun,
                        radius = w * 0.46f,
                    ),
                    radius = w * 0.46f,
                    center = sun,
                )
                for (ray in 0 until 8) {
                    val a = ray * (Math.PI.toFloat() / 4f) + phase * 0.6f
                    drawLine(
                        color = Color(0xFFFFC98A).copy(alpha = 0.35f),
                        start = sun,
                        end = sun + Offset(cos(a), sin(a)) * w * 0.42f,
                        strokeWidth = 2f.dp.toPx(),
                    )
                }
            }
            PresetGlyph.NEON_NIGHT -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF12082B), Color(0xFF05030F))))
                for (i in 0 until 5) {
                    val y = h * (0.2f + i * 0.15f)
                    val shift = sin(phase * 6.28f + i) * w * 0.08f
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color(0xFFFF2DA6), Color(0xFF00F0FF))),
                        start = Offset(w * 0.1f + shift, y),
                        end = Offset(w * 0.9f + shift, y),
                        strokeWidth = 3f.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    )
                }
                drawCircle(Color(0xFF00F0FF).copy(alpha = 0.8f), w * 0.06f, Offset(w * (0.3f + 0.4f * phase), h * 0.5f))
            }
            PresetGlyph.MOODY_MATTE -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF2A2A33), Color(0xFF101014))))
                drawRect(Color(0xFF6E7A8A).copy(alpha = 0.16f + 0.10f * phase))
                drawLine(Color(0xFF9AA6B8).copy(alpha = 0.5f), Offset(w * 0.12f, h * 0.7f), Offset(w * 0.88f, h * 0.3f), 2f.dp.toPx())
            }
            PresetGlyph.FILM_GRAIN -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF3A2A18), Color(0xFF120C06))))
                for (i in 0 until 90) {
                    val seed = i * 1.7f
                    val x = w * ((seed * 0.31f + phase * 0.2f) % 1f)
                    val y = h * ((seed * 0.57f) % 1f)
                    drawCircle(Color.White.copy(alpha = 0.10f + 0.18f * abs(sin(seed + phase * 6f))), 1.2f.dp.toPx(), Offset(x, y))
                }
            }
            PresetGlyph.PRISM -> {
                drawRect(Brush.linearGradient(listOf(Color(0xFF0B0A24), Color(0xFF1B1140))))
                val sweep = w * (-0.3f + 1.6f * phase)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFF8B6BFF).copy(alpha = 0.7f), Color(0xFF3FE0FF).copy(alpha = 0.6f), Color.Transparent),
                        startX = sweep - w * 0.2f,
                        endX = sweep + w * 0.2f,
                    ),
                )
                drawCircle(Color.White.copy(alpha = 0.7f), w * 0.05f, Offset(sweep, h * 0.5f))
            }
        }
    }
}

/** Animated preview glyph for a transition card. */
@Composable
private fun TransitionGlyphCanvas(glyph: TransitionGlyph, accent: Color, secondary: Color) {
    val theme = LocalArkTheme.current
    val phase = if (theme.ambientMotionEnabled) {
        val transition = rememberInfiniteTransition(label = "transition_glyph_$glyph")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_800, easing = LinearEasing), RepeatMode.Restart),
            label = "transition_glyph_phase_$glyph",
        )
        value
    } else {
        0.5f
    }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val split = w * phase
        when (glyph) {
            TransitionGlyph.WHIP_PAN -> {
                drawRect(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.85f), secondary.copy(alpha = 0.25f))))
                for (i in 0 until 9) {
                    val y = h * (0.1f + i * 0.1f)
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(w * 0.05f, y), Offset(w * (0.4f + 0.5f * phase), y), 2f.dp.toPx())
                }
            }
            TransitionGlyph.ZOOM_BLUR -> {
                for (ring in 1..6) {
                    val r = w * 0.08f * ring * (0.6f + 0.5f * phase)
                    drawCircle(accent.copy(alpha = 0.5f - ring * 0.06f), r, Offset(w / 2f, h / 2f), style = Stroke(2f.dp.toPx()))
                }
                drawCircle(Color.White.copy(alpha = 0.8f), w * 0.05f, Offset(w / 2f, h / 2f))
            }
            TransitionGlyph.FLASH_CUT -> {
                drawRect(Color(0xFF101018))
                drawRect(Color.White.copy(alpha = (1f - abs(phase - 0.5f) * 2f).coerceIn(0f, 1f)))
                drawRect(accent.copy(alpha = 0.35f * phase))
            }
            TransitionGlyph.GLITCH_SLICE -> {
                drawRect(Color(0xFF0A0A14))
                for (i in 0 until 7) {
                    val y = h * (0.08f + i * 0.13f)
                    val shift = sin(phase * 12f + i * 1.3f) * w * 0.16f
                    drawRect(Color(0xFFFF2DA6).copy(alpha = 0.55f), Offset(shift, y), Size(w, h * 0.05f))
                    drawRect(Color(0xFF00F0FF).copy(alpha = 0.45f), Offset(-shift, y + h * 0.03f), Size(w, h * 0.03f))
                }
            }
            TransitionGlyph.CROSS_DISSOLVE -> {
                drawRect(Brush.linearGradient(listOf(accent.copy(alpha = 1f - phase), secondary.copy(alpha = phase))))
                drawCircle(Color.White.copy(alpha = 0.5f), w * 0.12f, Offset(w * (0.2f + 0.6f * phase), h * 0.5f))
            }
            TransitionGlyph.LIGHT_LEAK -> {
                drawRect(Color(0xFF0B0710))
                val leak = Offset(w * (0.15f + 0.7f * phase), h * 0.3f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFB86B).copy(alpha = 0.95f), Color(0xFFFF5FD2).copy(alpha = 0.35f), Color.Transparent),
                        center = leak,
                        radius = w * 0.55f,
                    ),
                    radius = w * 0.55f,
                    center = leak,
                )
            }
            TransitionGlyph.FILM_BURN -> {
                drawRect(Color(0xFF120A06))
                val burnX = w * phase
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFF7A18).copy(alpha = 0.9f), Color(0xFFFFD166).copy(alpha = 0.8f), Color.Transparent),
                        startX = burnX - w * 0.25f,
                        endX = burnX + w * 0.1f,
                    ),
                )
                for (i in 0 until 26) {
                    val seed = i * 0.9f
                    drawCircle(
                        Color(0xFFFFB86B).copy(alpha = 0.5f * (1f - phase)),
                        2f.dp.toPx(),
                        Offset(burnX - w * 0.1f * ((seed * 0.7f) % 1f), h * ((seed * 0.43f) % 1f)),
                    )
                }
            }
        }
        // keep the split value referenced for future directional wipes
        if (split < 0f) drawRect(Color.Transparent)
    }
}

/** Unused-size guard kept for glyph layout tuning. */
internal fun glyphHint(size: Size): Float = size.width.coerceAtMost(size.height)

/** Unused-radius guard kept for glyph layout tuning. */
internal fun glyphRadius(size: Size): CornerRadius = CornerRadius(size.minDimension / 2f)