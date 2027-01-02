#!/usr/bin/env python3
"""Apply the NextGen engine/settings edits to SettingsRepository.kt (idempotent)."""
import re, pathlib

p = pathlib.Path("app/src/main/java/com/ruakstudio/arkeditor/engine/SettingsRepository.kt")
s = p.read_text()

def sub(old, new, count=1):
    global s
    assert old in s, f"missing anchor: {old[:70]!r}"
    s = s.replace(old, new, count)

# 1. AppSettings: new fields right after liveEngine.
sub(
    "    val liveEngine: ArkLiveEngine = ArkLiveEngine.OFF,\n",
    "    val liveEngine: ArkLiveEngine = ArkLiveEngine.OFF,\n"
    "    /** Frame budget for the Live Canvas Engine (2 GB RAM safe: 20 FPS low / 30 FPS balanced). */\n"
    "    val liveQuality: ArkLiveQuality = ArkLiveQuality.BALANCED_30,\n"
    "    /** Animated refractive glass borders + press-burst feedback on chrome surfaces. */\n"
    "    val animatedBorders: Boolean = true,\n",
)

# 2. Enums.
sub(
    "enum class ArkLiveEngine { OFF, EDIT_BAY, LENS, SCOPE }\n",
    "/**\n"
    " * Next-gen Live Canvas Engine modes. `OFF` renders a calm, static liquid-glass\n"
    " * depth field (never a flat box) in both light and dark themes.\n"
    " *\n"
    " * The legacy `EDIT_BAY` / `LENS` / `SCOPE` entries were removed on purpose: the\n"
    " * canvas engine was rebuilt from scratch, and `enumOrNull` below maps any stored\n"
    " * legacy value to `null` so old installs fall back to `OFF` instead of crashing.\n"
    " */\n"
    "enum class ArkLiveEngine { OFF, LIQUID_PRISM, CYBER_GRID, CINEMA_AURORA }\n"
    "\n"
    "/** Frame cap for the Live Canvas Engine. Low is the 2 GB RAM / battery-saver default. */\n"
    "enum class ArkLiveQuality { LOW_20, BALANCED_30 }\n",
)

# 3. AppearanceMode: Light / Dark / System.
sub(
    "enum class AppearanceMode {\n    DARK,\n    HIGH_CONTRAST_DARK,\n}\n",
    "enum class AppearanceMode {\n"
    "    /** Airy pearlescent liquid glass with dark ink typography. */\n"
    "    LIGHT,\n"
    "    /** Deep obsidian liquid glass with luminous refractive edges. */\n"
    "    DARK,\n"
    "    /** Follow the system dark/light setting at runtime. */\n"
    "    SYSTEM,\n"
    "    HIGH_CONTRAST_DARK,\n"
    "}\n",
)

# 4. Preference keys.
sub(
    '    val LIVE_ENGINE = stringPreferencesKey("ark_live_engine")\n',
    '    val LIVE_ENGINE = stringPreferencesKey("ark_live_engine")\n'
    '    val LIVE_QUALITY = stringPreferencesKey("ark_live_quality")\n'
    '    val ANIMATED_BORDERS = booleanPreferencesKey("ark_animated_borders")\n',
)

# 5. Readers.
sub(
    "    liveEngine = prefs[SettingsPreferenceKeys.LIVE_ENGINE]?.enumOrNull<ArkLiveEngine>() ?: ArkLiveEngine.OFF,\n",
    "    liveEngine = prefs[SettingsPreferenceKeys.LIVE_ENGINE]?.enumOrNull<ArkLiveEngine>() ?: ArkLiveEngine.OFF,\n"
    "    liveQuality = prefs[SettingsPreferenceKeys.LIVE_QUALITY]?.enumOrNull<ArkLiveQuality>()\n"
    "        ?: ArkLiveQuality.BALANCED_30,\n"
    "    animatedBorders = prefs[SettingsPreferenceKeys.ANIMATED_BORDERS] ?: true,\n",
)

# 6. Updaters.
sub(
    "    suspend fun updateLiveEngine(value: ArkLiveEngine) {\n"
    "        dataStore.edit { it[SettingsPreferenceKeys.LIVE_ENGINE] = value.name }\n"
    "    }\n",
    "    suspend fun updateLiveEngine(value: ArkLiveEngine) {\n"
    "        dataStore.edit { it[SettingsPreferenceKeys.LIVE_ENGINE] = value.name }\n"
    "    }\n"
    "\n"
    "    suspend fun updateLiveQuality(value: ArkLiveQuality) {\n"
    "        dataStore.edit { it[SettingsPreferenceKeys.LIVE_QUALITY] = value.name }\n"
    "    }\n"
    "\n"
    "    suspend fun updateAnimatedBorders(value: Boolean) {\n"
    "        dataStore.edit { it[SettingsPreferenceKeys.ANIMATED_BORDERS] = value }\n"
    "    }\n",
)

p.write_text(s)
print("SettingsRepository.kt patched OK")