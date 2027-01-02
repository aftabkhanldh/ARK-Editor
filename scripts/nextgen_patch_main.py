#!/usr/bin/env python3
"""MainActivity: SplashScreen API, >=3.2 s live splash, engine flags, editor edge accents."""
import pathlib

p = pathlib.Path("app/src/main/java/com/ruakstudio/arkeditor/MainActivity.kt")
s = p.read_text()

def sub(old, new, count=1):
    global s
    assert old in s, f"missing anchor: {old[:90]!r}"
    s = s.replace(old, new, count)

# imports
sub(
    "import androidx.core.view.WindowCompat\n",
    "import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen\nimport androidx.core.view.WindowCompat\n",
)
sub(
    "import com.ruakstudio.arkeditor.ui.glass.isBatterySaverActive\n",
    "import com.ruakstudio.arkeditor.ui.glass.EditorAmbientEdges\nimport com.ruakstudio.arkeditor.ui.glass.isBatterySaverActive\n",
)

# SplashScreen API first, before super.onCreate().
sub(
    "    override fun onCreate(savedInstanceState: Bundle?) {\n"
    "        super.onCreate(savedInstanceState)\n"
    "        enableEdgeToEdge()\n",
    "    override fun onCreate(savedInstanceState: Bundle?) {\n"
    "        // Android 12+ splash: the platform icon hands off to the Compose splash with\n"
    "        // the same background colour, so there is no double splash and no black flash.\n"
    "        installSplashScreen()\n"
    "        super.onCreate(savedInstanceState)\n"
    "        enableEdgeToEdge()\n",
)

# >= 3.2 s live splash with a smoothly filled progress bar.
old_splash = """            if (showSplash) {
                LaunchedEffect(Unit) {
                    val startMs = SystemClock.uptimeMillis()
                    // Real startup work: reset any legacy preview Pro flag, then warm DataStore + Room.
                    withContext(Dispatchers.IO) {
                        runCatching { settingsRepository.resetLegacyPreviewProUnlock() }
                        runCatching { settingsRepository.settings.first() }
                    }
                    startupProgress = 0.55f
                    withContext(Dispatchers.IO) {
                        runCatching { projectDao.getAllProjectsSnapshot() }
                    }
                    startupProgress = 0.88f
                    val elapsed = SystemClock.uptimeMillis() - startMs
                    val minVisibleMs = if (systemRemoveAnimations) 250L else 1050L
                    val maxCapMs = 1500L
                    val targetWait = (minVisibleMs - elapsed).coerceIn(0L, (maxCapMs - elapsed).coerceAtLeast(0L))
                    if (targetWait > 0L) delay(targetWait)
                    startupProgress = 1f
                    delay(if (systemRemoveAnimations) 80L else 180L)
                    showSplash = false
                }
            }
"""
new_splash = """            if (showSplash) {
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
"""
sub(old_splash, new_splash)

# Theme flags.
sub(
    "                pauseAmbientMotion = remember { isBatterySaverActive() },\n"
    "                liveEngine = settings.liveEngine,\n"
    "            ) {\n",
    "                pauseAmbientMotion = remember { isBatterySaverActive() },\n"
    "                liveEngine = settings.liveEngine,\n"
    "                liveQuality = settings.liveQuality,\n"
    "                animatedBorders = settings.animatedBorders,\n"
    "            ) {\n",
)

# Editor frame: engine flags + ambient edge accents (never over preview/timeline).
sub(
    "        animationLevel = settings.animationLevel,\n"
    "        hapticStrength = settings.hapticStrength,\n"
    "        uiSoundsEnabled = settings.uiSoundsEnabled,\n"
    "    ) {\n"
    "        Box(Modifier.fillMaxSize().background(Color(0xFF04060F)).safeDrawingPadding()) { content() }\n"
    "    }\n",
    "        animationLevel = settings.animationLevel,\n"
    "        hapticStrength = settings.hapticStrength,\n"
    "        uiSoundsEnabled = settings.uiSoundsEnabled,\n"
    "        liveQuality = settings.liveQuality,\n"
    "        animatedBorders = settings.animatedBorders,\n"
    "    ) {\n"
    "        // The Live Canvas Engine stays out of the preview and the timeline: the editor\n"
    "        // only gets quiet luminous rails hugging the outer workspace chrome.\n"
    "        Box(Modifier.fillMaxSize().background(Color(0xFF04060F)).safeDrawingPadding()) {\n"
    "            EditorAmbientEdges(theme = LocalArkTheme.current)\n"
    "            content()\n"
    "        }\n"
    "    }\n",
)

p.write_text(s)
print("MainActivity.kt patched OK")