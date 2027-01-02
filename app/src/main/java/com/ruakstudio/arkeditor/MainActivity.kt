package com.ruakstudio.arkeditor

import com.ruakstudio.arkeditor.ui.theme.LocalArkTheme
import com.ruakstudio.arkeditor.ui.pro.ProScreen
import com.ruakstudio.arkeditor.engine.ArkThemePreset
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.ruakstudio.arkeditor.engine.AppSettings
import com.ruakstudio.arkeditor.engine.IncomingDocumentIntentParser
import com.ruakstudio.arkeditor.engine.IncomingDocumentItem
import com.ruakstudio.arkeditor.engine.IncomingDocumentMetadata
import com.ruakstudio.arkeditor.engine.IncomingMediaIntentParser
import com.ruakstudio.arkeditor.engine.IncomingMediaItem
import com.ruakstudio.arkeditor.engine.ProjectShortcutPlanner
import com.ruakstudio.arkeditor.engine.SettingsRepository
import com.ruakstudio.arkeditor.engine.db.ProjectDao
import com.ruakstudio.arkeditor.engine.resolveMediaDisplayName
import com.ruakstudio.arkeditor.ui.editor.EditorScreen
import com.ruakstudio.arkeditor.ui.editor.LocalTabletopPosture
import com.ruakstudio.arkeditor.ui.projects.ProjectListScreen
import com.ruakstudio.arkeditor.ui.settings.SettingsScreen
import com.ruakstudio.arkeditor.ui.theme.ClearCutTheme
import dagger.hilt.android.AndroidEntryPoint
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import com.ruakstudio.arkeditor.ui.splash.ArkSplashScreen
import com.ruakstudio.arkeditor.ui.about.AboutScreen
import com.ruakstudio.arkeditor.ui.developer.DeveloperScreen
import com.ruakstudio.arkeditor.ui.glass.EditorAmbientEdges
import com.ruakstudio.arkeditor.ui.glass.isBatterySaverActive
import com.ruakstudio.arkeditor.ui.glass.shouldEnableGlassEffects
import com.ruakstudio.arkeditor.ui.home.ArkHomeScreen
import com.ruakstudio.arkeditor.engine.ProjectAutoSave
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var projectDao: ProjectDao

    @Inject
    lateinit var projectAutoSave: ProjectAutoSave

    private var pendingIncomingMedia by mutableStateOf<List<IncomingMediaItem>>(emptyList())
    private var pendingIncomingDocuments by mutableStateOf<List<IncomingDocumentItem>>(emptyList())
    private var pendingEditorOpen by mutableStateOf<PendingEditorOpen?>(null)
    private var pendingNewProjectShortcut by mutableStateOf(false)
    private var shortcutValidationJob: Job? = null
    private var incomingIntentJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 12+ splash: the platform icon hands off to the Compose splash with
        // the same background colour, so there is no double splash and no black flash.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // R8.3 — remove the translucent scrim Android draws under the
        // three-button navigation bar when the app is edge-to-edge. We
        // already render full-bleed under that bar, so the scrim adds
        // visual noise without preventing legibility.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        // Only parse the launch intent on a genuinely fresh start. Without
        // this, sharing media into ClearCut, then returning via Recents after
        // the process was killed, re-delivers the original SEND intent and
        // re-imports it into a DUPLICATE project (and duplicate managed-media
        // copies). onNewIntent still handles live re-delivery.
        if (shouldProcessLaunchIntent(savedInstanceState, intent)) {
            handleIncomingIntent(intent)
        }

        val shouldShowSplash = savedInstanceState == null && shouldShowLaunchSplash(intent)
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            var showSplash by remember { mutableStateOf(shouldShowSplash) }
            var startupProgress by remember { mutableStateOf(if (shouldShowSplash) 0.12f else 1f) }
            val systemRemoveAnimations = remember {
                runCatching {
                    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                }.getOrDefault(false)
            }

            if (showSplash) {
                LaunchedEffect(Unit) {
                    val startMs = SystemClock.uptimeMillis()
                    // Real startup work: reset any legacy preview Pro flag, then warm DataStore + Room.
                    withContext(Dispatchers.IO) {
                        runCatching { settingsRepository.resetLegacyPreviewProUnlock() }
                        runCatching { settingsRepository.settings.first() }
                    }
                    startupProgress = 0.34f
                    withContext(Dispatchers.IO) {
                        runCatching { projectDao.getAllProjectsSnapshot() }
                    }
                    startupProgress = 0.62f
                    // Brand rule: the live splash stays up for at least 3.2 seconds, and the
                    // bar keeps filling for the whole hold so it never looks frozen.
                    val minVisibleMs = if (systemRemoveAnimations) 400L else 3_200L
                    val elapsed = SystemClock.uptimeMillis() - startMs
                    val remaining = (minVisibleMs - elapsed).coerceAtLeast(0L)
                    val steps = (remaining / 50L).toInt().coerceAtLeast(1)
                    repeat(steps) { index ->
                        startupProgress = 0.62f + 0.38f * ((index + 1f) / steps)
                        delay(50L)
                    }
                    startupProgress = 1f
                    delay(if (systemRemoveAnimations) 80L else 240L)
                    showSplash = false
                }
            }

            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    runCatching { settingsRepository.resetLegacyPreviewProUnlock() }
                }
            }

            ClearCutTheme(
                appearanceMode = settings.appearanceMode,
                themePreset = settings.themePreset,
                accentOverrideHex = settings.accentOverrideHex,
                glassIntensity = settings.glassIntensity,
                blurStrength = settings.blurStrength,
                cornerStyle = settings.cornerStyle,
                reduceTransparency = settings.reduceTransparency,
                animationLevel = settings.animationLevel,
                hapticStrength = settings.hapticStrength,
                uiSoundsEnabled = settings.uiSoundsEnabled,
                allowGlassEffects = remember { shouldEnableGlassEffects() },
                systemAnimationsEnabled = !systemRemoveAnimations,
                pauseAmbientMotion = remember { isBatterySaverActive() },
                liveEngine = settings.liveEngine,
                liveQuality = settings.liveQuality,
                animatedBorders = settings.animatedBorders,
            ) {
                val navController = rememberNavController()
                val currentBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = currentBackStackEntry?.destination?.route
                val rootModifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .semantics { testTagsAsResourceId = true }
                var isTabletopPosture by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    WindowInfoTracker.getOrCreate(this@MainActivity)
                        .windowLayoutInfo(this@MainActivity)
                        .collect { layoutInfo ->
                            isTabletopPosture = layoutInfo.displayFeatures
                                .filterIsInstance<FoldingFeature>()
                                .any { feature ->
                                    feature.state == FoldingFeature.State.HALF_OPENED &&
                                        feature.orientation == FoldingFeature.Orientation.HORIZONTAL
                                }
                        }
                }

                LaunchedEffect(pendingIncomingMedia, currentRoute) {
                    if (pendingIncomingMedia.isNotEmpty() && currentRoute != null && currentRoute != "projects") {
                        navController.navigate("projects") {
                            launchSingleTop = true
                            popUpTo("projects") { inclusive = false }
                        }
                    }
                }

                LaunchedEffect(pendingIncomingDocuments, currentRoute) {
                    if (pendingIncomingDocuments.isNotEmpty() && currentRoute != null && currentRoute != "projects") {
                        navController.navigate("projects") {
                            launchSingleTop = true
                            popUpTo("projects") { inclusive = false }
                        }
                    }
                }

                LaunchedEffect(pendingNewProjectShortcut, currentRoute) {
                    if (pendingNewProjectShortcut && currentRoute != null && currentRoute != "projects") {
                        navController.navigate("projects") {
                            launchSingleTop = true
                            popUpTo("projects") { inclusive = false }
                        }
                    }
                }

                LaunchedEffect(pendingEditorOpen, currentRoute) {
                    val pending = pendingEditorOpen ?: return@LaunchedEffect
                    if (currentRoute == null) return@LaunchedEffect
                    navController.navigate(
                        "editor/${Uri.encode(pending.projectId)}?expectRecovery=${pending.expectRecovery}"
                    ) {
                        launchSingleTop = true
                    }
                    pendingEditorOpen = null
                }

                val openTutorial: () -> Unit = {
                    lifecycleScope.launch {
                        val projectId = withContext(Dispatchers.IO) {
                            projectDao.getAllProjectsSnapshot()
                                .maxByOrNull { it.updatedAt }
                                ?.id
                        }
                        val route = projectId?.let {
                            "editor/${Uri.encode(it)}?expectRecovery=false&replayTutorial=true"
                        } ?: "editor/tutorial?replayTutorial=true"
                        navController.navigate(route)
                    }
                }

                // Dark status-bar icons on light screens, light icons on dark ones and in the editor.
                val lightBars = LocalArkTheme.current.spec.isLight && currentRoute?.startsWith("editor") != true && !showSplash
                LaunchedEffect(lightBars, showSplash) {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = lightBars || showSplash
                        isAppearanceLightNavigationBars = lightBars || showSplash
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalTabletopPosture provides isTabletopPosture) {
                        NavHost(
                            navController = navController,
                            startDestination = "projects",
                            modifier = rootModifier
                        ) {
                            composable("projects") {
                                ArkHomeScreen(
                                    settings = settings,
                                    settingsRepository = settingsRepository,
                                    projectDao = projectDao,
                                    projectAutoSave = projectAutoSave,
                                    onProjectSelected = { projectId ->
                                        navController.navigate("editor/${Uri.encode(projectId)}?expectRecovery=false")
                                    },
                                    onOpenAbout = { navController.navigate("about") },
                                    onOpenDeveloper = { navController.navigate("developer") },
                                    onOpenEngineSettings = { navController.navigate("settings") },
                                    onReplayTutorial = openTutorial,
                                    onOpenPro = { navController.navigate("pro") },
                                    openNewProject = pendingNewProjectShortcut,
                                    onNewProjectOpened = { pendingNewProjectShortcut = false },
                                    pendingImportItems = pendingIncomingMedia,
                                    onPendingImportHandled = { pendingIncomingMedia = emptyList() },
                                    pendingDocumentItems = pendingIncomingDocuments,
                                    onPendingDocumentImportHandled = { pendingIncomingDocuments = emptyList() }
                                )
                            }
                            composable("pro") {
                                val scope = rememberCoroutineScope()
                                ProScreen(
                                    unlocked = settings.proUnlocked,
                                    onProUnlocked = { scope.launch { settingsRepository.updateProUnlocked(true) } },
                                    onBack = { navController.popBackStack() },
                                )
                            }
                            composable("about") {
                                AboutScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenDeveloper = { navController.navigate("developer") },
                                    onOpenNotices = { navController.navigate("settings") },
                                )
                            }
                            composable("developer") {
                                DeveloperScreen(
                                    onBack = { navController.popBackStack() },
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    onBack = { navController.popBackStack() },
                                    onReplayTutorial = openTutorial,
                                )
                            }
                            composable(
                                route = "editor/tutorial?replayTutorial={replayTutorial}",
                                arguments = listOf(
                                    navArgument("replayTutorial") {
                                        type = NavType.BoolType
                                        defaultValue = true
                                    }
                                )
                            ) {
                                EditorFrame(settings) {
                                    EditorScreen(
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                            composable(
                                route = "editor/{projectId}?expectRecovery={expectRecovery}&replayTutorial={replayTutorial}",
                                arguments = listOf(
                                    navArgument("expectRecovery") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    },
                                    navArgument("replayTutorial") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    }
                                )
                            ) {
                                EditorFrame(settings) {
                                    EditorScreen(
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(durationMillis = if (systemRemoveAnimations) 1 else 260)),
                    ) {
                        ArkSplashScreen(
                            startupProgress = startupProgress,
                            reduceMotion = systemRemoveAnimations,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun shouldProcessLaunchIntent(savedInstanceState: Bundle?, intent: Intent?): Boolean =
        shouldProcessLaunchIntent(savedInstanceState != null, intent?.flags ?: 0)

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (projectShortcutRoute(intent.action)) {
            ProjectShortcutRoute.NEW_PROJECT -> {
                pendingNewProjectShortcut = true
            }
            ProjectShortcutRoute.OPEN_RECENT -> {
                openMostRecentProject()
            }
            ProjectShortcutRoute.NONE -> when (intent.action) {
                Intent.ACTION_VIEW, Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> handleIncomingMediaIntent(intent)
                ProjectShortcutPlanner.ACTION_RESUME_RECOVERED -> {
                    validateShortcutProject(intent, expectRecovery = true)
                }
                ProjectShortcutPlanner.ACTION_OPEN_LAST_PROJECT -> {
                    validateShortcutProject(intent, expectRecovery = false)
                }
            }
        }
    }

    private fun openMostRecentProject() {
        shortcutValidationJob?.cancel()
        shortcutValidationJob = lifecycleScope.launch {
            val projectId = withContext(Dispatchers.IO) {
                projectDao.getAllProjectsSnapshot()
                    .maxByOrNull { it.updatedAt }
                    ?.id
            }
            if (projectId != null) {
                pendingEditorOpen = PendingEditorOpen(projectId = projectId, expectRecovery = false)
            }
        }
    }

    private fun validateShortcutProject(intent: Intent, expectRecovery: Boolean) {
        pendingEditorOpen = null
        val projectId = intent.getStringExtra(ProjectShortcutPlanner.EXTRA_PROJECT_ID)
            ?.takeIf { it.isNotBlank() }
            ?: return
        shortcutValidationJob?.cancel()
        shortcutValidationJob = lifecycleScope.launch {
            val projectExists = withContext(Dispatchers.IO) {
                projectDao.getProject(projectId) != null
            }
            if (projectExists) {
                pendingEditorOpen = PendingEditorOpen(projectId = projectId, expectRecovery = expectRecovery)
            }
        }
    }

    private fun handleIncomingMediaIntent(intent: Intent) {
        launchIncomingIntentWork {
            val readableMediaItems = withContext(Dispatchers.IO) {
                readableIncomingMediaItems(intent)
            }
            if (readableMediaItems.isNotEmpty()) {
                pendingIncomingMedia = readableMediaItems
            } else {
                val readableDocumentItems = withContext(Dispatchers.IO) {
                    readableIncomingDocumentItems(intent)
                }
                if (readableDocumentItems.isNotEmpty()) {
                    pendingIncomingDocuments = readableDocumentItems
                }
            }
        }
    }

    private fun handleIncomingDocumentIntent(intent: Intent) {
        launchIncomingIntentWork {
            val readableItems = withContext(Dispatchers.IO) {
                readableIncomingDocumentItems(intent)
            }
            if (readableItems.isNotEmpty()) {
                pendingIncomingDocuments = readableItems
            }
        }
    }

    private fun launchIncomingIntentWork(work: suspend () -> Unit) {
        incomingIntentJob?.cancel()
        incomingIntentJob = lifecycleScope.launch {
            work()
        }
    }

    /**
     * Content-provider calls stay inside the caller's IO context. A cloud-backed
     * DocumentsProvider can block on network or filesystem work even for a
     * seemingly harmless MIME or descriptor lookup.
     */
    private fun readableIncomingMediaItems(intent: Intent): List<IncomingMediaItem> {
        val parsed = IncomingMediaIntentParser.parse(intent) { uri ->
            runCatching { contentResolver.getType(uri) }.getOrNull()
        }
        return parsed.filter { item ->
            runCatching {
                contentResolver.openAssetFileDescriptor(item.uri, "r")?.use { descriptor ->
                    descriptor.length != 0L
                } ?: false
            }.getOrDefault(false)
        }
    }

    private fun readableIncomingDocumentItems(intent: Intent): List<IncomingDocumentItem> {
        val parsed = IncomingDocumentIntentParser.parse(intent) { uri ->
            incomingDocumentMetadata(uri, intent.type)
        }
        return parsed.filter { item ->
            runCatching {
                contentResolver.openAssetFileDescriptor(item.uri, "r")?.use { descriptor ->
                    descriptor.length != 0L
                } ?: false
            }.getOrDefault(false)
        }
    }

    private fun incomingDocumentMetadata(uri: Uri, intentMimeType: String?): IncomingDocumentMetadata {
        return IncomingDocumentMetadata(
            displayName = resolveMediaDisplayName(this, uri),
            mimeType = runCatching { contentResolver.getType(uri) }.getOrNull() ?: intentMimeType,
            sizeBytes = queryOpenableSize(uri)
        )
    }

    private fun queryOpenableSize(uri: Uri): Long? {
        return runCatching {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    companion object {
        const val ACTION_NEW_PROJECT = "com.ruakstudio.arkeditor.action.NEW_PROJECT"
        const val ACTION_OPEN_RECENT = "com.ruakstudio.arkeditor.action.OPEN_RECENT"
    }
}

/** The editor stays dark in every palette so footage is judged against a neutral canvas. */
@Composable
private fun EditorFrame(settings: AppSettings, content: @Composable () -> Unit) {
    ClearCutTheme(
        appearanceMode = settings.appearanceMode,
        themePreset = ArkThemePreset.AURORA_GLASS,
        animationLevel = settings.animationLevel,
        hapticStrength = settings.hapticStrength,
        uiSoundsEnabled = settings.uiSoundsEnabled,
        liveQuality = settings.liveQuality,
        animatedBorders = settings.animatedBorders,
    ) {
        // The Live Canvas Engine stays out of the preview and the timeline: the editor
        // only gets quiet luminous rails hugging the outer workspace chrome.
        Box(Modifier.fillMaxSize().background(Color(0xFF04060F)).safeDrawingPadding()) {
            EditorAmbientEdges(theme = LocalArkTheme.current)
            content()
        }
    }
}

private data class PendingEditorOpen(
    val projectId: String,
    val expectRecovery: Boolean,
)

internal enum class ProjectShortcutRoute {
    NEW_PROJECT,
    OPEN_RECENT,
    NONE,
}

internal fun projectShortcutRoute(action: String?): ProjectShortcutRoute = when (action) {
    MainActivity.ACTION_NEW_PROJECT -> ProjectShortcutRoute.NEW_PROJECT
    MainActivity.ACTION_OPEN_RECENT -> ProjectShortcutRoute.OPEN_RECENT
    else -> ProjectShortcutRoute.NONE
}

/**
 * The launch intent should be parsed only on a genuinely fresh start:
 * not after an Activity recreation (state was already handled) and not when
 * relaunched from Recents (`FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`), where the
 * original SEND intent is re-delivered and would re-import a duplicate.
 */
internal fun shouldProcessLaunchIntent(isRecreation: Boolean, intentFlags: Int): Boolean {
    if (isRecreation) return false
    return (intentFlags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0
}

/**
 * Show the animated brand splash only on normal launcher cold starts; skip it
 * immediately when the user shares media/documents or uses an app shortcut.
 */
internal fun shouldShowLaunchSplash(intent: Intent?): Boolean {
    val action = intent?.action ?: return true
    if (projectShortcutRoute(action) != ProjectShortcutRoute.NONE) return false
    return when (action) {
        Intent.ACTION_VIEW,
        Intent.ACTION_SEND,
        Intent.ACTION_SEND_MULTIPLE,
        ProjectShortcutPlanner.ACTION_RESUME_RECOVERED,
        ProjectShortcutPlanner.ACTION_OPEN_LAST_PROJECT,
        -> false
        else -> true
    }
}
