package com.ruakstudio.arkeditor.ui.settings

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.engine.AppSettings
import com.ruakstudio.arkeditor.engine.AppearanceMode
import com.ruakstudio.arkeditor.engine.ArkUiDensity
import com.ruakstudio.arkeditor.engine.SettingsRepository
import com.ruakstudio.arkeditor.ui.glass.GlassButton
import com.ruakstudio.arkeditor.ui.glass.GlassChip
import com.ruakstudio.arkeditor.ui.glass.GlassSlider
import com.ruakstudio.arkeditor.ui.glass.LiquidGlassCard
import com.ruakstudio.arkeditor.ui.glass.LiquidPill
import com.ruakstudio.arkeditor.ui.glass.arkPressable
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Categorized Settings Hub in 4 clean groups:
 *  1. Pro & Personalization (ARK Pro, merged Appearance & Themes)
 *  2. Editing & Export (Layout & Display, Editor & Timeline, Export Defaults)
 *  3. Storage & General (Storage & Backup, General)
 *  4. Engine, AI & Developer (Engine/AI/Privacy, Developer, About)
 *
 * The page title lives in the single top Liquid Glass header plate so nothing
 * duplicates or gets sliced while scrolling.
 */
@Composable
fun ArkSettingsHubScreen(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    onOpenThemeLab: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onReplayTutorial: () -> Unit,
    onOpenPro: () -> Unit,
    onSelectAppearanceMode: (AppearanceMode) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val theme = LocalArkTheme.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }
    var cacheBytes by remember {
        mutableStateOf(runCatching { context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L))
    }

    var openCategory by rememberSaveable { mutableStateOf<String?>(null) }
    fun show(id: String, words: String): Boolean =
        if (query.isBlank()) openCategory == id else words.contains(query.trim(), ignoreCase = true)
    BackHandler(enabled = openCategory != null || query.isNotBlank()) {
        openCategory = null
        query = ""
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search settings...", fontFamily = ArkFonts.Body, color = theme.spec.subtext) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = theme.accent) },
                singleLine = true,
                shape = RoundedCornerShape(theme.buttonCorner),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    unfocusedBorderColor = theme.spec.cardStroke,
                    focusedTextColor = theme.spec.text,
                    unfocusedTextColor = theme.spec.text,
                    focusedContainerColor = theme.spec.glassBase.copy(alpha = 0.62f),
                    unfocusedContainerColor = theme.spec.glassBase.copy(alpha = 0.42f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (query.isBlank() && openCategory == null) {
            item { SettingsGroupLabel("PRO & PERSONALIZATION") }
            item { CategoryRow("ARK Editor Pro", "Unlock crown tools & daily prompts", Icons.Rounded.WorkspacePremium, Color(0xFFFFC247), onOpenPro) }
            item { CategoryRow("Appearance & Themes", "Light/Dark/System, palettes, Live Engine & glass", Icons.Rounded.Palette, theme.accent, onOpenThemeLab) }

            item { SettingsGroupLabel("EDITING & EXPORT") }
            item { CategoryRow("Layout & display", "Density, dock labels & track height", Icons.Rounded.Dashboard, theme.spec.secondary) { openCategory = "layout" } }
            item { CategoryRow("Editor & timeline", "Snapping, waveforms, undo & delete", Icons.Rounded.Movie, theme.accent) { openCategory = "editor" } }
            item { CategoryRow("Export defaults", "Presets, watermark & notifications", Icons.Rounded.Upload, theme.spec.tertiary) { openCategory = "export" } }

            item { SettingsGroupLabel("STORAGE & GENERAL") }
            item { CategoryRow("Storage & backup", "Autosave interval & cache cleanup", Icons.Rounded.Storage, theme.spec.secondary) { openCategory = "storage" } }
            item { CategoryRow("General", "Language, tutorial & reset settings", Icons.Rounded.Language, theme.accent) { openCategory = "general" } }

            item { SettingsGroupLabel("ENGINE, AI & DEVELOPER") }
            item { CategoryRow("Engine, AI & privacy", "Models, diagnostics & licences", Icons.Rounded.Tune, theme.spec.tertiary, onOpenEngineSettings) }
            item { CategoryRow("Developer", "Aftab Khan · Ruak Studio", Icons.Rounded.Code, theme.accent, onOpenDeveloper) }
            item { CategoryRow("About", "Version ${com.ruakstudio.arkeditor.ArkEditorApp.VERSION} & open-source notices", Icons.Rounded.Info, theme.spec.secondary, onOpenAbout) }
        } else if (query.isBlank()) {
            item {
                LiquidPill(
                    text = "All settings",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    primary = false,
                    compact = true,
                    onClick = { openCategory = null },
                )
            }
        }

        // Layout
        if (show("layout", "layout dock labels density compact track height")) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Layout & display", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.spec.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ArkUiDensity.entries.forEach { d ->
                                GlassChip(
                                    label = d.name.lowercase().replaceFirstChar { it.uppercase() },
                                    selected = settings.uiDensity == d,
                                    onClick = { scope.launch { settingsRepository.updateUiDensity(d) } },
                                )
                            }
                        }
                        SettingToggleRow("Show dock labels", "Display text under navigation icons", settings.showDockLabels) { v ->
                            scope.launch { settingsRepository.updateShowDockLabels(v) }
                        }
                        GlassSlider(
                            label = "Timeline track height",
                            value = settings.defaultTrackHeight.toFloat(),
                            valueRange = 48f..120f,
                            valueLabel = "${settings.defaultTrackHeight} dp",
                            onValueChange = { scope.launch { settingsRepository.updateDefaultTrackHeight(it.toInt()) } },
                        )
                    }
                }
            }
        }

        // Editor
        if (show("editor", "editor photo duration snapping waveforms screen confirm delete undo")) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Editor & Timeline", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.spec.text)
                        GlassSlider(
                            label = "Default photo duration",
                            value = (settings.defaultPhotoDurationMs / 1000f),
                            valueRange = 1f..10f,
                            valueLabel = "${"%.1f".format(settings.defaultPhotoDurationMs / 1000f)} s",
                            onValueChange = { scope.launch { settingsRepository.updateDefaultPhotoDurationMs((it * 1000f).toLong()) } },
                        )
                        GlassSlider(
                            label = "Undo limit",
                            value = settings.undoLimit.toFloat(),
                            valueRange = 10f..150f,
                            valueLabel = "${settings.undoLimit} steps",
                            onValueChange = { scope.launch { settingsRepository.updateUndoLimit(it.toInt()) } },
                        )
                        SettingToggleRow("Magnetic snapping", "Snap clips to playhead, beats, and markers", settings.snappingEnabled) { v ->
                            scope.launch { settingsRepository.updateSnappingEnabled(v) }
                        }
                        SettingToggleRow("Show audio waveforms", "Render waveform bars on timeline clips", settings.showWaveforms) { v ->
                            scope.launch { settingsRepository.updateShowWaveforms(v) }
                        }
                        SettingToggleRow("Keep screen on", "Prevent sleep while editing or exporting", settings.keepScreenOn) { v ->
                            scope.launch { settingsRepository.updateKeepScreenOn(v) }
                        }
                        SettingToggleRow("Confirm before delete", "Ask before removing clips or projects", settings.confirmBeforeDelete) { v ->
                            scope.launch { settingsRepository.updateConfirmBeforeDelete(v) }
                        }
                    }
                }
            }
        }

        // Export
        if (show("export", "export watermark notification preset whatsapp reels shorts tiktok youtube")) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Export Defaults", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.spec.text)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("WHATSAPP" to "WhatsApp", "REELS" to "Reels", "SHORTS" to "Shorts", "TIKTOK" to "TikTok", "YOUTUBE" to "YouTube").forEach { (id, label) ->
                                GlassChip(
                                    label = label,
                                    selected = settings.defaultExportPreset == id,
                                    onClick = { scope.launch { settingsRepository.updateDefaultExportPreset(id) } },
                                )
                            }
                        }
                        SettingToggleRow("ARK Editor watermark", "Off by default — subtle corner badge when enabled", settings.exportWatermarkEnabled) { v ->
                            scope.launch { settingsRepository.updateExportWatermarkEnabled(v) }
                        }
                        SettingToggleRow("Finish notification", "Notify when background export completes", settings.exportFinishNotification) { v ->
                            scope.launch { settingsRepository.updateExportFinishNotification(v) }
                        }
                    }
                }
            }
        }

        // Storage & Data
        if (show("storage", "storage cache clear backup autosave")) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Storage & Backup", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.spec.text)
                        SettingToggleRow("Autosave projects", "Save changes automatically in the background", settings.autoSaveEnabled) { v ->
                            scope.launch { settingsRepository.updateAutoSave(v) }
                        }
                        GlassSlider(
                            label = "Autosave interval",
                            value = settings.autoSaveIntervalSec.toFloat(),
                            valueRange = 15f..300f,
                            valueLabel = "${settings.autoSaveIntervalSec}s",
                            onValueChange = { scope.launch { settingsRepository.updateAutoSaveInterval(it.toInt()) } },
                        )
                        GlassSlider(
                            label = "Cache limit",
                            value = settings.cacheLimitMb.toFloat(),
                            valueRange = 128f..2048f,
                            valueLabel = "${settings.cacheLimitMb} MB",
                            onValueChange = { scope.launch { settingsRepository.updateCacheLimitMb(it.toInt()) } },
                        )
                        val cacheMb = cacheBytes / (1024f * 1024f)
                        LiquidPill(
                            text = "Clear Cache (${"%.1f".format(cacheMb)} MB)",
                            icon = Icons.Rounded.DeleteSweep,
                            primary = false,
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                    }
                                    cacheBytes = 0L
                                    Toast.makeText(context, "Cache cleared", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // General: Language (incl. Hindi), Tutorial replay, Reset
        if (show("general", "general language hindi english spanish chinese tutorial reset")) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("General", fontFamily = ArkFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.spec.text)
                        Text("Language", fontFamily = ArkFonts.Body, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = theme.spec.text)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("en" to "English", "hi" to "हिन्दी", "es" to "Español", "zh-CN" to "中文").forEach { (tag, label) ->
                                GlassChip(
                                    label = label,
                                    selected = false,
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val lm = context.getSystemService(LocaleManager::class.java)
                                            lm?.applicationLocales = LocaleList.forLanguageTags(tag)
                                        } else {
                                            Toast.makeText(context, "Per-app language requires Android 13+; change system language.", Toast.LENGTH_LONG).show()
                                        }
                                    },
                                )
                            }
                        }
                        GlassButton("Replay tutorial", onReplayTutorial, Modifier.fillMaxWidth(), icon = Icons.Rounded.Settings, primary = false)
                        GlassButton("Reset settings", { showResetConfirm = true }, Modifier.fillMaxWidth(), icon = Icons.Rounded.RestartAlt, primary = false)
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset all settings?") },
            text = { Text("This restores default themes, dock layout, editor, and export preferences. Your projects stay safe.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    scope.launch {
                        settingsRepository.resetAllSettings()
                        Toast.makeText(context, "Settings reset", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    val theme = LocalArkTheme.current
    Text(
        text = text,
        fontFamily = ArkFonts.Display,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        color = theme.accent.copy(alpha = 0.90f),
        modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp),
    )
}

@Composable
private fun CategoryRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
) {
    val theme = LocalArkTheme.current
    val badgeShape = RoundedCornerShape(12.dp)
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(13.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(badgeShape)
                    .background(iconTint.copy(alpha = 0.16f))
                    .border(1.dp, iconTint.copy(alpha = 0.34f), badgeShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontFamily = ArkFonts.Display,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = theme.spec.text,
                )
                Text(
                    subtitle,
                    fontFamily = ArkFonts.Body,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = theme.spec.subtext,
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = theme.spec.subtext)
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val theme = LocalArkTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontFamily = ArkFonts.Body, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = theme.spec.text)
            Text(subtitle, fontFamily = ArkFonts.Body, fontSize = 11.sp, color = theme.spec.subtext)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = theme.accent),
        )
    }
}
