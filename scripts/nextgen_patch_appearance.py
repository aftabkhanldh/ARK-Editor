#!/usr/bin/env python3
"""NextGen appearance patch: Light / Dark / System modes + runtime quality flags."""
import pathlib, re

# ---------------------------------------------------------------- ArkTheme.kt
p = pathlib.Path("app/src/main/java/com/ruakstudio/arkeditor/ui/theme/ArkTheme.kt")
s = p.read_text()

start = s.index("    /**\n     * Pearlescent light-mode twin of any spec.")
end = s.index("    val accentSwatches: List<Pair<String, Color>> = listOf(")
block = s[start:end]
# Dedent the member-extension block by 4 spaces so it becomes top-level.
dedented = "\n".join(line[4:] if line.startswith("    ") else line for line in block.split("\n"))
s = s[:start] + s[end:]
anchor = "val LocalArkTheme = staticCompositionLocalOf {"
s = s.replace(anchor, dedented.rstrip() + "\n\n" + anchor, 1)
p.write_text(s)
print("ArkTheme.kt: light helpers hoisted to top level")

# ------------------------------------------------------------------- Theme.kt
p = pathlib.Path("app/src/main/java/com/ruakstudio/arkeditor/ui/theme/Theme.kt")
s = p.read_text()

def sub(old, new, count=1):
    global s
    assert old in s, f"missing anchor: {old[:80]!r}"
    s = s.replace(old, new, count)

# imports
sub(
    "import androidx.compose.runtime.Composable\n",
    "import androidx.compose.foundation.isSystemInDarkTheme\nimport androidx.compose.runtime.Composable\n",
)
sub(
    "import com.ruakstudio.arkeditor.engine.AppearanceMode\n",
    "import com.ruakstudio.arkeditor.engine.AppearanceMode\nimport com.ruakstudio.arkeditor.engine.ArkLiveQuality\n",
)

# resolveMode + colorSchemeFor + colorsFor
sub(
    "    fun resolveMode(mode: AppearanceMode): AppearanceMode = mode\n",
    "    /**\n"
    "     * Resolves a user-facing appearance choice to a concrete scheme. `SYSTEM` follows\n"
    "     * the platform dark/light setting, which is the one thing a stored preference\n"
    "     * cannot know ahead of time.\n"
    "     */\n"
    "    fun resolveMode(mode: AppearanceMode, systemDark: Boolean = false): AppearanceMode = when (mode) {\n"
    "        AppearanceMode.SYSTEM -> if (systemDark) AppearanceMode.DARK else AppearanceMode.LIGHT\n"
    "        else -> mode\n"
    "    }\n",
)
sub(
    "    fun colorSchemeFor(resolvedMode: AppearanceMode) = when (resolvedMode) {\n"
    "        AppearanceMode.HIGH_CONTRAST_DARK -> ClearCutHighContrastColorScheme\n"
    "        AppearanceMode.DARK -> ClearCutDarkColorScheme\n"
    "    }\n",
    "    fun colorSchemeFor(resolvedMode: AppearanceMode) = when (resolvedMode) {\n"
    "        AppearanceMode.HIGH_CONTRAST_DARK -> ClearCutHighContrastColorScheme\n"
    "        AppearanceMode.DARK -> ClearCutDarkColorScheme\n"
    "        // SYSTEM is resolved before it reaches here; LIGHT is the safe default.\n"
    "        AppearanceMode.LIGHT, AppearanceMode.SYSTEM -> ClearCutLightColorScheme\n"
    "    }\n",
)
sub(
    "    fun colorsFor(resolvedMode: AppearanceMode): ClearCutSemanticColors = when (resolvedMode) {\n",
    "    fun colorsFor(resolvedMode: AppearanceMode): ClearCutSemanticColors = when (resolvedMode) {\n"
    "        AppearanceMode.LIGHT, AppearanceMode.SYSTEM -> ClearCutSemanticColors(\n"
    "            mode = AppearanceMode.LIGHT,\n"
    "            highContrast = false,\n"
    "            background = Color(0xFFF3F1FC),\n"
    "            backgroundMid = Color(0xFFE6E8F8),\n"
    "            panel = Color(0xFFF6F4FE),\n"
    "            panelRaised = Color(0xFFFFFFFF),\n"
    "            panelHighest = Color(0xFFEAE8FA),\n"
    "            cardStroke = Color(0x335B46E8),\n"
    "            cardStrokeStrong = Color(0x665B46E8),\n"
    "            text = Color(0xFF1D1940),\n"
    "            subtext = Color(0xFF5F5A82),\n"
    "            subtextStrong = Color(0xFF393459),\n"
    "            disabledText = Color(0xFF8A85A8),\n"
    "            accent = Color(0xFF5B46E8),\n"
    "            accentSecondary = Color(0xFF12828F),\n"
    "            success = Color(0xFF1B7F4B),\n"
    "            warning = Color(0xFF9A6200),\n"
    "            danger = Color(0xFFC62850),\n"
    "            focusRing = Color(0xFF5B46E8),\n"
    "            canvas = Color(0xFF0B0B14),\n"
    "            selectedSurface = Color(0xFF5B46E8),\n"
    "            disabledSurface = Color(0xFFE3E1F2),\n"
    "            surfaceBase = Color(0xFFF3F1FC),\n"
    "            surfaceLow = Color(0xFFF6F4FE),\n"
    "            surface = Color(0xFFFFFFFF),\n"
    "            surfaceHigh = Color(0xFFEAE8FA),\n"
    "            overlay = Color(0xFF8A85A8),\n"
    "            overlayStrong = Color(0xFF5F5A82),\n"
    "            onAccent = Color(0xFFFFFFFF),\n"
    "        )\n",
)

# Light color scheme next to the dark ones.
sub(
    "private val ClearCutDarkColorScheme = darkColorScheme(\n",
    "private val ClearCutLightColorScheme = lightColorScheme(\n"
    "    primary = Color(0xFF5B46E8),\n"
    "    onPrimary = Color.White,\n"
    "    primaryContainer = Color(0xFFE4E0FF),\n"
    "    onPrimaryContainer = Color(0xFF2A1E86),\n"
    "    secondary = Color(0xFF12828F),\n"
    "    onSecondary = Color.White,\n"
    "    secondaryContainer = Color(0xFFD6F2F4),\n"
    "    onSecondaryContainer = Color(0xFF06414A),\n"
    "    tertiary = Color(0xFFC0407A),\n"
    "    onTertiary = Color.White,\n"
    "    tertiaryContainer = Color(0xFFFBDCE9),\n"
    "    onTertiaryContainer = Color(0xFF6E1B41),\n"
    "    error = Color(0xFFC62850),\n"
    "    onError = Color.White,\n"
    "    errorContainer = Color(0xFFFBDCE4),\n"
    "    onErrorContainer = Color(0xFF7A1230),\n"
    "    background = Color(0xFFF3F1FC),\n"
    "    onBackground = Color(0xFF1D1940),\n"
    "    surface = Color(0xFFF6F4FE),\n"
    "    onSurface = Color(0xFF1D1940),\n"
    "    surfaceVariant = Color(0xFFFFFFFF),\n"
    "    onSurfaceVariant = Color(0xFF393459),\n"
    "    outline = Color(0xFF6B64A8),\n"
    "    outlineVariant = Color(0xFFC9C4E8),\n"
    "    inverseSurface = Color(0xFF1D1940),\n"
    "    inverseOnSurface = Color(0xFFF3F1FC),\n"
    "    inversePrimary = Color(0xFFB7A9FF),\n"
    "    surfaceDim = Color(0xFFE6E8F8),\n"
    "    surfaceBright = Color(0xFFFFFFFF),\n"
    "    surfaceContainerLowest = Color(0xFFFFFFFF),\n"
    "    surfaceContainerLow = Color(0xFFF6F4FE),\n"
    "    surfaceContainer = Color(0xFFEFEDFB),\n"
    "    surfaceContainerHigh = Color(0xFFEAE8FA),\n"
    "    surfaceContainerHighest = Color(0xFFE1DEF6),\n"
    ")\n"
    "\n"
    "private val ClearCutDarkColorScheme = darkColorScheme(\n",
)
sub(
    "import androidx.compose.material3.darkColorScheme\n",
    "import androidx.compose.material3.darkColorScheme\nimport androidx.compose.material3.lightColorScheme\n",
)

# ClearCutTheme signature + body.
sub(
    "    pauseAmbientMotion: Boolean = false,\n"
    "    liveEngine: com.ruakstudio.arkeditor.engine.ArkLiveEngine = com.ruakstudio.arkeditor.engine.ArkLiveEngine.OFF,\n"
    "    content: @Composable () -> Unit\n",
    "    pauseAmbientMotion: Boolean = false,\n"
    "    liveEngine: com.ruakstudio.arkeditor.engine.ArkLiveEngine = com.ruakstudio.arkeditor.engine.ArkLiveEngine.OFF,\n"
    "    liveQuality: ArkLiveQuality = ArkLiveQuality.BALANCED_30,\n"
    "    animatedBorders: Boolean = true,\n"
    "    content: @Composable () -> Unit\n",
)
sub(
    "    val resolvedMode = ClearCutThemeDefaults.resolveMode(appearanceMode)\n"
    "    val highContrast = resolvedMode == AppearanceMode.HIGH_CONTRAST_DARK\n"
    "    val engineSpec = ArkThemeCatalog.forEngine(liveEngine)\n"
    "    val spec = engineSpec ?: ArkThemeCatalog.forPreset(themePreset)\n",
    "    val systemDark = isSystemInDarkTheme()\n"
    "    val resolvedMode = ClearCutThemeDefaults.resolveMode(appearanceMode, systemDark)\n"
    "    val highContrast = resolvedMode == AppearanceMode.HIGH_CONTRAST_DARK\n"
    "    val engineSpec = ArkThemeCatalog.forEngine(liveEngine)\n"
    "    val baseSpec = engineSpec ?: ArkThemeCatalog.forPreset(themePreset)\n"
    "    // Light mode is a first-class look: every palette (and every Live Engine mode)\n"
    "    // gets its pearlescent liquid-glass twin instead of a dark card on a light page.\n"
    "    val spec = if (resolvedMode == AppearanceMode.LIGHT) baseSpec.lightVariant() else baseSpec\n",
)
sub(
    "        pauseAmbientMotion = pauseAmbientMotion,\n        liveEngine = liveEngine,\n    )\n",
    "        pauseAmbientMotion = pauseAmbientMotion,\n        liveEngine = liveEngine,\n        liveQuality = liveQuality,\n        animatedBorders = animatedBorders,\n    )\n",
)

p.write_text(s)
print("Theme.kt patched OK")