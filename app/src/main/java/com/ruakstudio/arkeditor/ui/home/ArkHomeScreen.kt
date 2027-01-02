package com.ruakstudio.arkeditor.ui.home

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruakstudio.arkeditor.R
import com.ruakstudio.arkeditor.engine.AppSettings
import com.ruakstudio.arkeditor.engine.AppearanceMode
import com.ruakstudio.arkeditor.engine.ArkLiveQuality
import com.ruakstudio.arkeditor.engine.IncomingDocumentItem
import com.ruakstudio.arkeditor.engine.IncomingMediaItem
import com.ruakstudio.arkeditor.engine.ProjectAutoSave
import com.ruakstudio.arkeditor.engine.SettingsRepository
import com.ruakstudio.arkeditor.engine.db.ProjectDao
import com.ruakstudio.arkeditor.ui.brand.ArkBrandLogo
import com.ruakstudio.arkeditor.ui.glass.DockScrim
import com.ruakstudio.arkeditor.ui.glass.GlassTabBar
import com.ruakstudio.arkeditor.ui.glass.GlassTabItem
import com.ruakstudio.arkeditor.ui.glass.LiquidGlassMetrics
import com.ruakstudio.arkeditor.ui.glass.LiquidPill
import com.ruakstudio.arkeditor.ui.glass.LiveCanvasHost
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
private const val TAB_THEMES = "themes"
private const val TAB_SETTINGS = "settings"

/**
 * Home shell: Live Canvas Engine backdrop, brand header, five glass tabs and a
 * floating dock with a frosted scrim behind it.
 *
 * Every tab receives a bottom `contentPadding` equal to the dock height plus the
 * navigation-bar inset plus breathing room, so scrolled cards stop above the dock
 * instead of colliding with its labels.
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

    // Switch back to Projects immediately whenever an external share/open/shortcut arrives.
    if ((pendingImportItems.isNotEmpty() || pendingDocumentItems.isNotEmpty() || openNewProject) && activeTab != TAB_PROJECTS) {
        activeTab = TAB_PROJECTS
    }

    val tabs = listOf(
        GlassTabItem(TAB_PROJECTS, "Projects", Icons.Rounded.Folder),
        GlassTabItem(TAB_TEMPLATES, "Templates", Icons.Rounded.AutoAwesomeMotion),
        GlassTabItem(TAB_PROMPTS, "Prompts", Icons.Rounded.AutoAwesome),
        GlassTabItem(TAB_THEMES, "Themes", Icons.Rounded.Palette),
        GlassTabItem(TAB_SETTINGS, "Settings", Icons.Rounded.Settings),
    )

    var showExitDialog by remember { mutableStateOf(false) }
    val activity = LocalContext.current as? Activity
    // Declared before the tab content, so a screen's own BackHandler wins over this one.
    BackHandler {
        if (activeTab != TAB_PROJECTS) activeTab = TAB_PROJECTS else showExitDialog = true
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

    // Dock reserve: dock height + navigation inset + breathing room, shared by every tab.
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockReserve = LiquidGlassMetrics.DockHeight + LiquidGlassMetrics.DockBreathingRoom + navigationBarsBottom
    val tabContentPadding = PaddingValues(top = 8.dp, bottom = dockReserve + 12.dp)

    LiveCanvasHost(modifier = modifier, theme = theme) {
        Column(modifier = Modifier.fillMaxSize()) {
            ArkBrandHeader(
                onOpenPro = onOpenPro,
                proUnlocked = settings.proUnlocked,
            )

            Crossfade(
                targetState = activeTab,
                animationSpec = tween(durationMillis = theme.scaledDuration(180)),
                label = "home_tab_crossfade",
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { tab ->
                when (tab) {
                    TAB_PROJECTS -> Box(Modifier.fillMaxSize().padding(bottom = dockReserve)) {
                        ProjectListScreen(
                            onProjectSelected = onProjectSelected,
                            onSettings = { activeTab = TAB_SETTINGS },
                            onOpenPro = onOpenPro,
                            openNewProject = openNewProject,
                            onNewProjectOpened = onNewProjectOpened,
                            pendingImportItems = pendingImportItems,
                            onPendingImportHandled = onPendingImportHandled,
                            pendingDocumentItems = pendingDocumentItems,
                            onPendingDocumentImportHandled = onPendingDocumentImportHandled,
                        )
                    }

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

                    TAB_THEMES -> ThemeLabScreen(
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
                        onOpenThemeLab = { activeTab = TAB_THEMES },
                        onOpenAbout = onOpenAbout,
                        onOpenDeveloper = onOpenDeveloper,
                        onOpenEngineSettings = onOpenEngineSettings,
                        onReplayTutorial = onReplayTutorial,
                        onOpenPro = onOpenPro,
                        onSelectAppearanceMode = { scope.launch { settingsRepository.updateAppearanceMode(it) } },
                        contentPadding = tabContentPadding,
                    )
                }
            }
        }

        // Frosted fade + floating dock, painted above the scrolling content.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            DockScrim(height = dockReserve + 40.dp)
            GlassTabBar(
                items = tabs,
                selectedId = activeTab,
                onSelect = { activeTab = it },
                showLabels = settings.showDockLabels,
                modifier = Modifier.navigationBarsPadding(),
            )
        }
    }
}

/** Compact brand header: emblem, wordmark and the Pro pill. Replaces the old gear icon. */
@Composable
private fun ArkBrandHeader(
    onOpenPro: () -> Unit,
    proUnlocked: Boolean,
) {
    val theme = LocalArkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArkBrandLogo(logoHeight = 40.dp, showPlate = true, modifier = Modifier.width(96.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "ARK Editor",
                fontFamily = ArkFonts.Display,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = theme.spec.text,
            )
            Text(
                text = "Your next cut starts here",
                fontFamily = ArkFonts.Body,
                fontSize = 11.sp,
                color = theme.spec.subtext,
            )
        }
        LiquidPill(
            text = if (proUnlocked) "Pro" else "Go Pro",
            icon = Icons.Rounded.WorkspacePremium,
            primary = !proUnlocked,
            onClick = onOpenPro,
        )
    }
}