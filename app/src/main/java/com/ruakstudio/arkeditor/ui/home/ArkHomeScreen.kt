package com.ruakstudio.arkeditor.ui.home

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.engine.AppSettings
import com.ruakstudio.arkeditor.engine.IncomingDocumentItem
import com.ruakstudio.arkeditor.engine.IncomingMediaItem
import com.ruakstudio.arkeditor.engine.ProjectAutoSave
import com.ruakstudio.arkeditor.engine.SettingsRepository
import com.ruakstudio.arkeditor.engine.db.ProjectDao
import com.ruakstudio.arkeditor.ui.brand.ArkBrandMark
import com.ruakstudio.arkeditor.ui.glass.GlassIconButton
import com.ruakstudio.arkeditor.ui.glass.GlassSurface
import com.ruakstudio.arkeditor.ui.glass.GlassTabBar
import com.ruakstudio.arkeditor.ui.glass.GlassTabItem
import com.ruakstudio.arkeditor.ui.glass.LiquidPill
import com.ruakstudio.arkeditor.ui.glass.LiveCanvasHost
import com.ruakstudio.arkeditor.ui.pro.ProComingSoonSheet
import com.ruakstudio.arkeditor.ui.projects.ProjectListScreen
import com.ruakstudio.arkeditor.ui.prompthub.PromptHubScreen
import com.ruakstudio.arkeditor.ui.settings.ArkSettingsHubScreen
import com.ruakstudio.arkeditor.ui.templates.TemplatesScreen
import com.ruakstudio.arkeditor.ui.theme.ArkFonts
import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import com.ruakstudio.arkeditor.ui.themelab.ThemeLabScreen
import kotlinx.coroutines.launch

private const val TAB_PROJECTS = "projects"
private const val TAB_TEMPLATES = "templates"
private const val TAB_PROMPTS = "prompts"
private const val TAB_SETTINGS = "settings"

/**
 * Clean 3-band Liquid Glass Home Shell:
 *  1. Single self-contained Top Glass Header Plate (`statusBarsPadding()` inside)
 *  2. Clipped scrollable content viewport (`weight(1f).clipToBounds()`) — ZERO bleed
 *     behind the top header, bottom dock, or Android system navigation bar
 *  3. Clean 4-tab Liquid Glass Bottom Dock (`navigationBarsPadding()`), with NO black
 *     gradient scrim overlay above it.
 *
 * Themes & Appearance live inside Settings -> Appearance & Themes so the main
 * bottom navigation stays focused on 4 core tabs.
 */
@Composable
fun ArkHomeScreen(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    projectDao: ProjectDao,
    projectAutoSave: ProjectAutoSave,
    onProjectSelected: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onReplayTutorial: () -> Unit,
    onOpenPro: () -> Unit,
    openNewProject: Boolean,
    onNewProjectOpened: () -> Unit,
    pendingImportItems: List<IncomingMediaItem>,
    onPendingImportHandled: () -> Unit,
    pendingDocumentItems: List<IncomingDocumentItem>,
    onPendingDocumentImportHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalArkTheme.current
    val scope = rememberCoroutineScope()
    var activeTab by rememberSaveable { mutableStateOf(TAB_PROJECTS) }
    var showAppearanceAndThemes by rememberSaveable { mutableStateOf(false) }
    var showProSheet by remember { mutableStateOf(false) }

    // Switch back to Projects immediately whenever an external share/open/shortcut arrives.
    if ((pendingImportItems.isNotEmpty() || pendingDocumentItems.isNotEmpty() || openNewProject) && activeTab != TAB_PROJECTS) {
        activeTab = TAB_PROJECTS
        showAppearanceAndThemes = false
    }

    val tabs = listOf(
        GlassTabItem(TAB_PROJECTS, "Projects", Icons.Rounded.Folder),
        GlassTabItem(TAB_TEMPLATES, "Templates", Icons.Rounded.AutoAwesomeMotion),
        GlassTabItem(TAB_PROMPTS, "Prompts", Icons.Rounded.AutoAwesome),
        GlassTabItem(TAB_SETTINGS, "Settings", Icons.Rounded.Settings),
    )

    var showExitDialog by remember { mutableStateOf(false) }
    val activity = LocalContext.current as? Activity
    BackHandler {
        when {
            activeTab == TAB_SETTINGS && showAppearanceAndThemes -> showAppearanceAndThemes = false
            activeTab != TAB_PROJECTS -> activeTab = TAB_PROJECTS
            else -> showExitDialog = true
        }
    }
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.home_exit_title)) },
            text = { Text(stringResource(R.string.home_exit_body)) },
            confirmButton = { TextButton(onClick = { activity?.finish() }) { Text(stringResource(R.string.home_exit_ok)) } },
            dismissButton = { TextButton(onClick = { showExitDialog = false }) { Text(stringResource(R.string.home_exit_cancel)) } },
        )
    }
    if (showProSheet) {
        ProComingSoonSheet(onDismiss = { showProSheet = false })
    }

    // Content sits strictly inside the clipped middle viewport, so only compact breathing padding is needed.
    val tabContentPadding = PaddingValues(top = 8.dp, bottom = 20.dp)

    val headerTitle = when {
        activeTab == TAB_PROJECTS -> "ARK Editor"
        activeTab == TAB_TEMPLATES -> "Templates"
        activeTab == TAB_PROMPTS -> "Prompts"
        activeTab == TAB_SETTINGS && showAppearanceAndThemes -> "Appearance & Themes"
        else -> "Settings"
    }
    val headerSubtitle = when {
        activeTab == TAB_PROJECTS -> "Ruak Studio"
        activeTab == TAB_TEMPLATES -> "Reels, intro blurs & transitions"
        activeTab == TAB_PROMPTS -> "200 offline direct-action prompts"
        activeTab == TAB_SETTINGS && showAppearanceAndThemes -> "Palettes, live engine & glass"
        else -> "Preferences, editor & studio"
    }

    LiveCanvasHost(modifier = modifier, theme = theme) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Single self-contained Liquid Glass top header plate (respects status bar inset).
            ArkTopGlassHeader(
                title = headerTitle,
                subtitle = headerSubtitle,
                showBrandMark = activeTab == TAB_PROJECTS,
                showBack = activeTab == TAB_SETTINGS && showAppearanceAndThemes,
                onBack = { showAppearanceAndThemes = false },
                proUnlocked = settings.proUnlocked,
                onOpenPro = { showProSheet = true },
            )

            // 2. Clipped scrollable content viewport — ZERO bleed behind header, dock, or system nav buttons.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
            ) {
                Crossfade(
                    targetState = if (activeTab == TAB_SETTINGS && showAppearanceAndThemes) "appearance_themes" else activeTab,
                    animationSpec = tween(durationMillis = theme.scaledDuration(180)),
                    label = "home_tab_crossfade",
                    modifier = Modifier.fillMaxSize(),
                ) { tab ->
                    when (tab) {
                        TAB_PROJECTS -> ProjectListScreen(
                            onProjectSelected = onProjectSelected,
                            onSettings = { activeTab = TAB_SETTINGS },
                            onOpenPro = { showProSheet = true },
                            openNewProject = openNewProject,
                            onNewProjectOpened = onNewProjectOpened,
                            pendingImportItems = pendingImportItems,
                            onPendingImportHandled = onPendingImportHandled,
                            pendingDocumentItems = pendingDocumentItems,
                            onPendingDocumentImportHandled = onPendingDocumentImportHandled,
                        )

                        TAB_TEMPLATES -> TemplatesScreen(
                            favoriteIds = settings.favoriteTemplates,
                            onToggleFavorite = { id -> scope.launch { settingsRepository.toggleFavoriteTemplate(id) } },
                            projectDao = projectDao,
                            projectAutoSave = projectAutoSave,
                            onOpenProject = onProjectSelected,
                            contentPadding = tabContentPadding,
                        )

                        TAB_PROMPTS -> PromptHubScreen(
                            favoriteIds = settings.favoritePrompts,
                            onToggleFavorite = { id -> scope.launch { settingsRepository.toggleFavoritePrompt(id) } },
                            contentPadding = tabContentPadding,
                        )

                        "appearance_themes" -> ThemeLabScreen(
                            settings = settings,
                            onSelectPreset = { scope.launch { settingsRepository.updateThemePreset(it) } },
                            onSelectAccentHex = { scope.launch { settingsRepository.updateAccentOverrideHex(it) } },
                            onGlassIntensityChange = { scope.launch { settingsRepository.updateGlassIntensity(it) } },
                            onBlurStrengthChange = { scope.launch { settingsRepository.updateBlurStrength(it) } },
                            onCornerStyleChange = { scope.launch { settingsRepository.updateCornerStyle(it) } },
                            onReduceTransparencyChange = { scope.launch { settingsRepository.updateReduceTransparency(it) } },
                            onAnimationLevelChange = { scope.launch { settingsRepository.updateAnimationLevel(it) } },
                            onHapticStrengthChange = { scope.launch { settingsRepository.updateHapticStrength(it) } },
                            onUiSoundsChange = { scope.launch { settingsRepository.updateUiSoundsEnabled(it) } },
                            onSelectLiveEngine = { scope.launch { settingsRepository.updateLiveEngine(it) } },
                            onSelectAppearanceMode = { scope.launch { settingsRepository.updateAppearanceMode(it) } },
                            onLiveQualityChange = { scope.launch { settingsRepository.updateLiveQuality(it) } },
                            onAnimatedBordersChange = { scope.launch { settingsRepository.updateAnimatedBorders(it) } },
                            contentPadding = tabContentPadding,
                        )

                        TAB_SETTINGS -> ArkSettingsHubScreen(
                            settings = settings,
                            settingsRepository = settingsRepository,
                            onOpenThemeLab = { showAppearanceAndThemes = true },
                            onOpenAbout = onOpenAbout,
                            onOpenDeveloper = onOpenDeveloper,
                            onOpenEngineSettings = onOpenEngineSettings,
                            onReplayTutorial = onReplayTutorial,
                            onOpenPro = { showProSheet = true },
                            onSelectAppearanceMode = { scope.launch { settingsRepository.updateAppearanceMode(it) } },
                            contentPadding = tabContentPadding,
                        )
                    }
                }
            }

            // 3. Clean 4-tab 3D reflective Liquid Glass dock strictly above system navigation bar.
            //    No DockScrim black gradient band above it.
            GlassTabBar(
                items = tabs,
                selectedId = activeTab,
                onSelect = { selected ->
                    if (selected != TAB_SETTINGS) showAppearanceAndThemes = false
                    activeTab = selected
                },
                showLabels = settings.showDockLabels,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            )
        }
    }
}

/**
 * Single self-contained Liquid Glass header plate anchored below the status bar.
 * Nothing scrolls underneath it, so titles are never sliced mid-word.
 */
@Composable
private fun ArkTopGlassHeader(
    title: String,
    subtitle: String,
    showBrandMark: Boolean,
    showBack: Boolean,
    onBack: () -> Unit,
    proUnlocked: Boolean,
    onOpenPro: () -> Unit,
) {
    val theme = LocalArkTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            tint = theme.spec.glassBase,
            elevation = 8.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    showBack -> GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        size = 40.dp,
                    )
                    showBrandMark -> ArkBrandMark(size = 40.dp, showPlate = true)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = ArkFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = theme.spec.text,
                    )
                    Text(
                        text = subtitle,
                        fontFamily = ArkFonts.Body,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = theme.spec.subtext,
                    )
                }
                Spacer(Modifier.width(4.dp))
                LiquidPill(
                    text = if (proUnlocked) "Pro" else "Go Pro",
                    icon = Icons.Rounded.WorkspacePremium,
                    primary = !proUnlocked,
                    compact = true,
                    onClick = onOpenPro,
                )
            }
        }
    }
}