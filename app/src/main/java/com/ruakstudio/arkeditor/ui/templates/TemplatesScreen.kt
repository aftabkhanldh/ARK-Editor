package com.ruakstudio.arkeditor.ui.templates

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.ruakstudio.arkeditor.ui.glass.GlassButton
import com.ruakstudio.arkeditor.ui.glass.GlassChip
import com.ruakstudio.arkeditor.ui.glass.GlassIconButton
import com.ruakstudio.arkeditor.ui.glass.GlassSurface
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            result.onSuccess { id ->
                onOpenProject(id)
            }.onFailure { err ->
                Toast.makeText(context, "Could not create template project: ${err.message}", Toast.LENGTH_LONG).show()
            }
        }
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
        columns = GridCells.Adaptive(minSize = 156.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Templates", fontFamily = ArkFonts.Display, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = theme.spec.text)
                Text(
                    text = "${templates.size} offline JSON templates — pick your clips and open straight in the editor.",
                    fontFamily = ArkFonts.Body,
                    fontSize = 13.sp,
                    color = theme.spec.subtext,
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    GlassChip(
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

    previewTemplate?.let { tpl ->
        Dialog(
            onDismissRequest = { previewTemplate = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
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
                                text = "${tpl.category} • ${if (tpl.aspectRatio == AspectRatio.RATIO_9_16) "9:16" else "16:9"} • ${tpl.slots.size} clips • ${tpl.totalDurationMs / 1000.0}s",
                                fontFamily = ArkFonts.Body,
                                fontSize = 12.sp,
                                color = theme.accent,
                            )
                        }
                        GlassIconButton(Icons.Rounded.Close, "Close", onClick = { previewTemplate = null })
                    }

                    Text(tpl.description, fontFamily = ArkFonts.Body, fontSize = 13.sp, color = theme.spec.subtextStrong)

                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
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

                    GlassButton(
                        text = if (building) "Building..." else "Use template",
                        icon = Icons.Rounded.PlayArrow,
                        enabled = !building,
                        onClick = {
                            previewTemplate = null
                            pendingTemplate = tpl
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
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
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .arkPressable(label = "Preview ${template.name}", onClick = onClick),
        contentPadding = PaddingValues(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (template.aspectRatio == AspectRatio.RATIO_9_16) 0.85f else 1.45f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(gradient.map { it.copy(alpha = 0.72f) })),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesomeMotion,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.Center),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${if (template.aspectRatio == AspectRatio.RATIO_9_16) "9:16" else "16:9"} • ${template.slots.size} clips",
                        fontFamily = ArkFonts.Body,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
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
                    modifier = Modifier
                        .size(22.dp)
                        .arkPressable(label = "Favorite ${template.name}", onClick = onToggleFavorite),
                )
            }
        }
    }
}
