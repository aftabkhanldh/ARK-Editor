package com.ruakstudio.arkeditor.engine

import com.ruakstudio.arkeditor.engine.whisper.WhisperLanguages
import android.content.Context
import com.ruakstudio.arkeditor.engine.AppLog
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStoreFile
import com.ruakstudio.arkeditor.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private const val SETTINGS_DATASTORE_NAME = "arkeditor_settings"

data class AppSettings(
    val defaultResolution: Resolution = Resolution.FHD_1080P,
    val defaultFrameRate: Int = 30,
    val defaultAspectRatio: AspectRatio = AspectRatio.RATIO_16_9,
    val defaultCodec: String = "H264",
    val proxyEnabled: Boolean = true,
    val autoSaveEnabled: Boolean = true,
    val autoSaveIntervalSec: Int = 60,
    val proxyResolution: ProxyResolution = ProxyResolution.QUARTER,
    val editorMode: String = "Pro",
    val hapticEnabled: Boolean = true,
    val showWaveforms: Boolean = true,
    val defaultTrackHeight: Int = 64,
    val snapToBeat: Boolean = false,
    val snapToMarker: Boolean = true,
    /** Null means the cache follows the automatic heap/8 policy. */
    val thumbnailCacheSizeMb: Int? = null,
    val defaultExportQuality: String = "HIGH",
    val aiModelWifiOnly: Boolean = true,
    /** Auto Captions language as a Whisper code. Blank follows the app's language. */
    val transcriptionLanguage: String = "",
    // v3.69: UI-mode flags. `desktopMode` is auto-detected from the device
    // config (Samsung DeX, Chromebook, or generic large-screen + mouse). It
    // can still be user-overridden via [updateDesktopModeOverride]. `oneHandedMode`
    // is strictly user-opt-in and intended for phone-width sessions.
    val oneHandedMode: Boolean = false,
    val desktopModeOverride: DesktopOverride = DesktopOverride.AUTO,
    // v3.69: optional AcoustID API key for content-ID lookup. Empty = use the
    // local hash-only path (see ContentIdEngine).
    val acoustIdApiKey: String = "",
    val includeDiagnosticTimelineShape: Boolean = false,
    /**
     * Include the raw encoder error text in a shared diagnostics bundle. Off by
     * default: a codec error can quote a filename, a caption, or a path, and generic
     * redaction cannot recognise arbitrary user text. With only the error class, though,
     * a triager often cannot tell two different failures apart -- so this is the user's
     * call to make, explicitly.
     */
    val includeDiagnosticRawErrorText: Boolean = false,
    val includeDiagnosticHeapDump: Boolean = false,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    // Versioned explicit consent for MediaPipe on-device Tasks (selfie
    // segmentation, face detection). 0 = no consent. The MediaPipe Tasks SDK
    // uploads anonymous performance metrics to Google via Play Services
    // DataTransport, so no ImageSegmenter/FaceDetector may be constructed until
    // the stored version is at least MediaPipeUsageGate.CONSENT_VERSION. Bumping
    // the gate's CONSENT_VERSION forces re-consent after a material disclosure
    // change. Off by default; all non-MediaPipe editing works without it.
    val mediaPipeConsentVersion: Int = 0,
    // ARK Editor v1.0 — Liquid Glass, Theme Lab, Layout, Editor, Export, Hub
    val themePreset: ArkThemePreset = ArkThemePreset.LIQUID_LIGHT,
    val liveEngine: ArkLiveEngine = ArkLiveEngine.OFF,
    /** Frame budget for the Live Canvas Engine (2 GB RAM safe: 20 FPS low / 30 FPS balanced). */
    val liveQuality: ArkLiveQuality = ArkLiveQuality.BALANCED_30,
    /** Animated refractive glass borders + press-burst feedback on chrome surfaces. */
    val animatedBorders: Boolean = true,
    val proUnlocked: Boolean = false,
    val accentOverrideHex: String = "",
    val glassIntensity: Float = 0.72f,
    val blurStrength: Float = 0.65f,
    val cornerStyle: ArkCornerStyle = ArkCornerStyle.SOFT,
    val reduceTransparency: Boolean = false,
    val animationLevel: ArkAnimationLevel = ArkAnimationLevel.FULL,
    val hapticStrength: ArkHapticStrength = ArkHapticStrength.MEDIUM,
    val uiSoundsEnabled: Boolean = false,
    val handedness: ArkHandedness = ArkHandedness.RIGHT,
    val showDockLabels: Boolean = true,
    val pinnedDockTools: String = DEFAULT_PINNED_DOCK_TOOLS,
    val uiDensity: ArkUiDensity = ArkUiDensity.COMFORTABLE,
    val defaultPhotoDurationMs: Long = 3_000L,
    val defaultTransitionType: String = "NONE",
    val snappingEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val undoLimit: Int = 50,
    val defaultExportPreset: String = "REELS",
    val exportFileNamePattern: String = "ARK_{date}_{time}",
    val exportSaveFolder: String = "Movies/ARKEditor",
    val exportWatermarkEnabled: Boolean = false,
    val exportFinishNotification: Boolean = true,
    val cacheLimitMb: Int = 512,
    val favoritePrompts: Set<String> = emptySet(),
    val favoriteTemplates: Set<String> = emptySet(),
) {
    companion object {
        const val DEFAULT_PINNED_DOCK_TOOLS = "edit,audio,text,effects,filters,adjust,overlay,captions"
    }
}

/**
 * Next-gen Live Canvas Engine modes. `OFF` renders a calm, static liquid-glass
 * depth field (never a flat box) in both light and dark themes.
 *
 * The legacy `EDIT_BAY` / `LENS` / `SCOPE` entries were removed on purpose: the
 * canvas engine was rebuilt from scratch, and `enumOrNull` below maps any stored
 * legacy value to `null` so old installs fall back to `OFF` instead of crashing.
 */
enum class ArkLiveEngine { OFF, LIQUID_PRISM, CYBER_GRID, CINEMA_AURORA }

/** Frame cap for the Live Canvas Engine. Low is the 2 GB RAM / battery-saver default. */
enum class ArkLiveQuality { LOW_20, BALANCED_30 }
enum class ArkThemePreset { LIQUID_LIGHT, AURORA_GLASS, GOLDEN_HOUR, NEON_REEL }
enum class ArkCornerStyle { SOFT, ROUND, SHARP }
enum class ArkAnimationLevel { FULL, REDUCED, OFF }
enum class ArkHapticStrength { OFF, LIGHT, MEDIUM, STRONG }
enum class ArkHandedness { RIGHT, LEFT }
enum class ArkUiDensity { COMFORTABLE, COMPACT }

enum class DesktopOverride { AUTO, FORCE_ON, FORCE_OFF }

/**
 * The appearance schemes ARK Editor implements.
 */
enum class AppearanceMode {
    /** Airy pearlescent liquid glass with dark ink typography. */
    LIGHT,
    /** Deep obsidian liquid glass with luminous refractive edges. */
    DARK,
    /** Follow the system dark/light setting at runtime. */
    SYSTEM,
    HIGH_CONTRAST_DARK,
}

internal object SettingsPreferenceKeys {
    val RESOLUTION = stringPreferencesKey("default_resolution")
    val FRAME_RATE = intPreferencesKey("default_frame_rate")
    val ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
    val AUTO_SAVE = booleanPreferencesKey("auto_save_enabled")
    val AUTO_SAVE_INTERVAL = intPreferencesKey("auto_save_interval_sec")
    val PROXY_RES = stringPreferencesKey("proxy_resolution")
    val DEFAULT_CODEC = stringPreferencesKey("default_codec")
    val PROXY_ENABLED = booleanPreferencesKey("proxy_enabled")
    val FAVORITE_EFFECTS = stringSetPreferencesKey("favorite_effects")
    val RECENT_EFFECTS = stringPreferencesKey("recent_effects")
    val EDITOR_MODE = stringPreferencesKey("editor_mode")
    val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
    val SHOW_WAVEFORMS = booleanPreferencesKey("show_waveforms")
    val DEFAULT_TRACK_HEIGHT = intPreferencesKey("default_track_height")
    val SNAP_TO_BEAT = booleanPreferencesKey("snap_to_beat")
    val SNAP_TO_MARKER = booleanPreferencesKey("snap_to_marker")
    val THUMBNAIL_CACHE_SIZE_MB = intPreferencesKey("thumbnail_cache_size_mb")
    val DEFAULT_EXPORT_QUALITY = stringPreferencesKey("default_export_quality")
    val AI_MODEL_WIFI_ONLY = booleanPreferencesKey("ai_model_wifi_only")
    val TRANSCRIPTION_LANGUAGE = stringPreferencesKey("transcription_language")
    val ONE_HANDED_MODE = booleanPreferencesKey("one_handed_mode")
    val DESKTOP_OVERRIDE = stringPreferencesKey("desktop_override")
    val ACOUSTID_KEY = stringPreferencesKey("acoustid_api_key")
    val INCLUDE_DIAGNOSTIC_TIMELINE_SHAPE = booleanPreferencesKey("include_diagnostic_timeline_shape")
    val INCLUDE_DIAGNOSTIC_RAW_ERROR_TEXT = booleanPreferencesKey("include_diagnostic_raw_error_text")
    val INCLUDE_DIAGNOSTIC_HEAP_DUMP = booleanPreferencesKey("include_diagnostic_heap_dump")
    val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
    val MEDIA_PIPE_CONSENT_VERSION = intPreferencesKey("mediapipe_consent_version")
    val THEME_PRESET = stringPreferencesKey("ark_theme_preset")
    val LIVE_ENGINE = stringPreferencesKey("ark_live_engine")
    val LIVE_QUALITY = stringPreferencesKey("ark_live_quality")
    val ANIMATED_BORDERS = booleanPreferencesKey("ark_animated_borders")
    val PRO_UNLOCKED = booleanPreferencesKey("ark_pro_unlocked")
    val PRO_RESET_V2_DONE = booleanPreferencesKey("ark_pro_reset_v2_done")
    val ACCENT_OVERRIDE_HEX = stringPreferencesKey("ark_accent_override_hex")
    val GLASS_INTENSITY = floatPreferencesKey("ark_glass_intensity")
    val BLUR_STRENGTH = floatPreferencesKey("ark_blur_strength")
    val CORNER_STYLE = stringPreferencesKey("ark_corner_style")
    val REDUCE_TRANSPARENCY = booleanPreferencesKey("ark_reduce_transparency")
    val ANIMATION_LEVEL = stringPreferencesKey("ark_animation_level")
    val HAPTIC_STRENGTH = stringPreferencesKey("ark_haptic_strength")
    val UI_SOUNDS_ENABLED = booleanPreferencesKey("ark_ui_sounds_enabled")
    val HANDEDNESS = stringPreferencesKey("ark_handedness")
    val SHOW_DOCK_LABELS = booleanPreferencesKey("ark_show_dock_labels")
    val PINNED_DOCK_TOOLS = stringPreferencesKey("ark_pinned_dock_tools")
    val UI_DENSITY = stringPreferencesKey("ark_ui_density")
    val DEFAULT_PHOTO_DURATION_MS = longPreferencesKey("ark_default_photo_duration_ms")
    val DEFAULT_TRANSITION_TYPE = stringPreferencesKey("ark_default_transition_type")
    val SNAPPING_ENABLED = booleanPreferencesKey("ark_snapping_enabled")
    val KEEP_SCREEN_ON = booleanPreferencesKey("ark_keep_screen_on")
    val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("ark_confirm_before_delete")
    val UNDO_LIMIT = intPreferencesKey("ark_undo_limit")
    val DEFAULT_EXPORT_PRESET = stringPreferencesKey("ark_default_export_preset")
    val EXPORT_FILENAME_PATTERN = stringPreferencesKey("ark_export_filename_pattern")
    val EXPORT_SAVE_FOLDER = stringPreferencesKey("ark_export_save_folder")
    val EXPORT_WATERMARK_ENABLED = booleanPreferencesKey("ark_export_watermark_enabled")
    val EXPORT_FINISH_NOTIFICATION = booleanPreferencesKey("ark_export_finish_notification")
    val CACHE_LIMIT_MB = intPreferencesKey("ark_cache_limit_mb")
    val FAVORITE_PROMPTS = stringSetPreferencesKey("ark_favorite_prompts")
    val FAVORITE_TEMPLATES = stringSetPreferencesKey("ark_favorite_templates")
}

internal fun mapPreferencesToAppSettings(prefs: Preferences): AppSettings = AppSettings(
    defaultResolution = prefs[SettingsPreferenceKeys.RESOLUTION]?.enumOrNull<Resolution>() ?: Resolution.FHD_1080P,
    defaultFrameRate = prefs[SettingsPreferenceKeys.FRAME_RATE]?.takeIf { it in 1..120 } ?: 30,
    defaultAspectRatio = prefs[SettingsPreferenceKeys.ASPECT_RATIO]?.enumOrNull<AspectRatio>()
        ?: AspectRatio.RATIO_16_9,
    defaultCodec = prefs[SettingsPreferenceKeys.DEFAULT_CODEC]
        ?.takeIf { codec -> runCatching { VideoCodec.valueOf(codec) }.isSuccess }
        ?: VideoCodec.H264.name,
    proxyEnabled = prefs[SettingsPreferenceKeys.PROXY_ENABLED] ?: true,
    autoSaveEnabled = prefs[SettingsPreferenceKeys.AUTO_SAVE] ?: true,
    autoSaveIntervalSec = prefs[SettingsPreferenceKeys.AUTO_SAVE_INTERVAL]?.takeIf { it in 15..300 } ?: 60,
    proxyResolution = prefs[SettingsPreferenceKeys.PROXY_RES]?.enumOrNull<ProxyResolution>()
        ?: ProxyResolution.QUARTER,
    editorMode = prefs[SettingsPreferenceKeys.EDITOR_MODE]
        ?.takeIf { it == "Easy" || it == "Pro" }
        ?: "Pro",
    hapticEnabled = prefs[SettingsPreferenceKeys.HAPTIC_ENABLED] ?: true,
    showWaveforms = prefs[SettingsPreferenceKeys.SHOW_WAVEFORMS] ?: true,
    defaultTrackHeight = prefs[SettingsPreferenceKeys.DEFAULT_TRACK_HEIGHT]?.takeIf { it in 48..120 } ?: 64,
    snapToBeat = prefs[SettingsPreferenceKeys.SNAP_TO_BEAT] ?: false,
    snapToMarker = prefs[SettingsPreferenceKeys.SNAP_TO_MARKER] ?: true,
    thumbnailCacheSizeMb = prefs[SettingsPreferenceKeys.THUMBNAIL_CACHE_SIZE_MB]?.takeIf { it in 32..512 },
    defaultExportQuality = prefs[SettingsPreferenceKeys.DEFAULT_EXPORT_QUALITY]
        ?.takeIf { quality -> runCatching { ExportQuality.valueOf(quality) }.isSuccess }
        ?: ExportQuality.HIGH.name,
    aiModelWifiOnly = prefs[SettingsPreferenceKeys.AI_MODEL_WIFI_ONLY] ?: true,
    transcriptionLanguage = prefs[SettingsPreferenceKeys.TRANSCRIPTION_LANGUAGE]
        ?.takeIf(WhisperLanguages::isValidPreference)
        ?.let(WhisperLanguages::normalize)
        ?: "",
    oneHandedMode = prefs[SettingsPreferenceKeys.ONE_HANDED_MODE] ?: false,
    desktopModeOverride = prefs[SettingsPreferenceKeys.DESKTOP_OVERRIDE]?.enumOrNull<DesktopOverride>()
        ?: DesktopOverride.AUTO,
    acoustIdApiKey = prefs[SettingsPreferenceKeys.ACOUSTID_KEY] ?: "",
    includeDiagnosticTimelineShape = prefs[SettingsPreferenceKeys.INCLUDE_DIAGNOSTIC_TIMELINE_SHAPE] ?: false,
    includeDiagnosticRawErrorText = prefs[SettingsPreferenceKeys.INCLUDE_DIAGNOSTIC_RAW_ERROR_TEXT] ?: false,
    includeDiagnosticHeapDump = prefs[SettingsPreferenceKeys.INCLUDE_DIAGNOSTIC_HEAP_DUMP] ?: false,
    appearanceMode = prefs[SettingsPreferenceKeys.APPEARANCE_MODE]?.enumOrNull<AppearanceMode>()
        ?: AppearanceMode.DARK,
    mediaPipeConsentVersion = prefs[SettingsPreferenceKeys.MEDIA_PIPE_CONSENT_VERSION]?.takeIf { it >= 0 } ?: 0,
    themePreset = prefs[SettingsPreferenceKeys.THEME_PRESET]?.enumOrNull<ArkThemePreset>()
        ?: ArkThemePreset.LIQUID_LIGHT,
    liveEngine = prefs[SettingsPreferenceKeys.LIVE_ENGINE]?.enumOrNull<ArkLiveEngine>() ?: ArkLiveEngine.OFF,
    liveQuality = prefs[SettingsPreferenceKeys.LIVE_QUALITY]?.enumOrNull<ArkLiveQuality>()
        ?: ArkLiveQuality.BALANCED_30,
    animatedBorders = prefs[SettingsPreferenceKeys.ANIMATED_BORDERS] ?: true,
    proUnlocked = prefs[SettingsPreferenceKeys.PRO_UNLOCKED] ?: false,
    accentOverrideHex = prefs[SettingsPreferenceKeys.ACCENT_OVERRIDE_HEX] ?: "",
    glassIntensity = prefs[SettingsPreferenceKeys.GLASS_INTENSITY]?.coerceIn(0f, 1f) ?: 0.72f,
    blurStrength = prefs[SettingsPreferenceKeys.BLUR_STRENGTH]?.coerceIn(0f, 1f) ?: 0.65f,
    cornerStyle = prefs[SettingsPreferenceKeys.CORNER_STYLE]?.enumOrNull<ArkCornerStyle>()
        ?: ArkCornerStyle.SOFT,
    reduceTransparency = prefs[SettingsPreferenceKeys.REDUCE_TRANSPARENCY] ?: false,
    animationLevel = prefs[SettingsPreferenceKeys.ANIMATION_LEVEL]?.enumOrNull<ArkAnimationLevel>()
        ?: ArkAnimationLevel.FULL,
    hapticStrength = prefs[SettingsPreferenceKeys.HAPTIC_STRENGTH]?.enumOrNull<ArkHapticStrength>()
        ?: ArkHapticStrength.MEDIUM,
    uiSoundsEnabled = prefs[SettingsPreferenceKeys.UI_SOUNDS_ENABLED] ?: false,
    handedness = prefs[SettingsPreferenceKeys.HANDEDNESS]?.enumOrNull<ArkHandedness>()
        ?: ArkHandedness.RIGHT,
    showDockLabels = prefs[SettingsPreferenceKeys.SHOW_DOCK_LABELS] ?: true,
    pinnedDockTools = prefs[SettingsPreferenceKeys.PINNED_DOCK_TOOLS]?.takeIf { it.isNotBlank() }
        ?: AppSettings.DEFAULT_PINNED_DOCK_TOOLS,
    uiDensity = prefs[SettingsPreferenceKeys.UI_DENSITY]?.enumOrNull<ArkUiDensity>()
        ?: ArkUiDensity.COMFORTABLE,
    defaultPhotoDurationMs = prefs[SettingsPreferenceKeys.DEFAULT_PHOTO_DURATION_MS]?.takeIf { it in 500L..15_000L }
        ?: 3_000L,
    defaultTransitionType = prefs[SettingsPreferenceKeys.DEFAULT_TRANSITION_TYPE] ?: "NONE",
    snappingEnabled = prefs[SettingsPreferenceKeys.SNAPPING_ENABLED] ?: true,
    keepScreenOn = prefs[SettingsPreferenceKeys.KEEP_SCREEN_ON] ?: true,
    confirmBeforeDelete = prefs[SettingsPreferenceKeys.CONFIRM_BEFORE_DELETE] ?: true,
    undoLimit = prefs[SettingsPreferenceKeys.UNDO_LIMIT]?.takeIf { it in 10..200 } ?: 50,
    defaultExportPreset = prefs[SettingsPreferenceKeys.DEFAULT_EXPORT_PRESET] ?: "REELS",
    exportFileNamePattern = prefs[SettingsPreferenceKeys.EXPORT_FILENAME_PATTERN]?.takeIf { it.isNotBlank() }
        ?: "ARK_{date}_{time}",
    exportSaveFolder = prefs[SettingsPreferenceKeys.EXPORT_SAVE_FOLDER]?.takeIf { it.isNotBlank() }
        ?: "Movies/ARKEditor",
    exportWatermarkEnabled = prefs[SettingsPreferenceKeys.EXPORT_WATERMARK_ENABLED] ?: false,
    exportFinishNotification = prefs[SettingsPreferenceKeys.EXPORT_FINISH_NOTIFICATION] ?: true,
    cacheLimitMb = prefs[SettingsPreferenceKeys.CACHE_LIMIT_MB]?.takeIf { it in 64..4096 } ?: 512,
    favoritePrompts = prefs[SettingsPreferenceKeys.FAVORITE_PROMPTS] ?: emptySet(),
    favoriteTemplates = prefs[SettingsPreferenceKeys.FAVORITE_TEMPLATES] ?: emptySet(),
)

internal fun createClearCutSettingsDataStore(
    context: Context,
    resetReportStore: SettingsResetReportStore,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
): DataStore<Preferences> = createClearCutSettingsDataStore(
    produceFile = { context.preferencesDataStoreFile(SETTINGS_DATASTORE_NAME) },
    resetReportStore = resetReportStore,
    scope = scope,
)

internal fun createClearCutSettingsDataStore(
    produceFile: () -> java.io.File,
    resetReportStore: SettingsResetReportStore,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler {
            resetReportStore.recordCorruptionReset(it)
            runCatching { produceFile().delete() }.onFailure { deleteError ->
                AppLog.w("SettingsRepository", "Could not remove corrupt settings file before reset", deleteError)
            }
            emptyPreferences()
        },
        scope = scope,
        produceFile = produceFile,
    )

private inline fun <reified T : Enum<T>> String.enumOrNull(): T? =
    runCatching { enumValueOf<T>(this) }.getOrNull()

@Singleton
class SettingsRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val resetReportStore: SettingsResetReportStore,
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        resetReportStore: SettingsResetReportStore,
    ) : this(
        dataStore = createClearCutSettingsDataStore(context, resetReportStore),
        resetReportStore = resetReportStore,
    )

    private val data: Flow<Preferences> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }

    val settings: Flow<AppSettings> = data
        .map(::mapPreferencesToAppSettings)

    suspend fun updateResolution(value: Resolution) {
        dataStore.edit { it[SettingsPreferenceKeys.RESOLUTION] = value.name }
    }

    suspend fun updateFrameRate(value: Int) {
        val validated = value.coerceIn(1, 120)
        dataStore.edit { it[SettingsPreferenceKeys.FRAME_RATE] = validated }
    }

    suspend fun updateAspectRatio(value: AspectRatio) {
        dataStore.edit { it[SettingsPreferenceKeys.ASPECT_RATIO] = value.name }
    }

    suspend fun updateAutoSave(enabled: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.AUTO_SAVE] = enabled }
    }

    suspend fun updateAutoSaveInterval(sec: Int) {
        dataStore.edit { it[SettingsPreferenceKeys.AUTO_SAVE_INTERVAL] = sec.coerceIn(15, 300) }
    }

    suspend fun updateProxyResolution(value: ProxyResolution) {
        dataStore.edit { it[SettingsPreferenceKeys.PROXY_RES] = value.name }
    }

    suspend fun updateDefaultCodec(value: String) {
        // Validate against known enum values to prevent storing garbage from corrupt settings
        val validated = try {
            VideoCodec.valueOf(value).name
        } catch (_: IllegalArgumentException) {
            AppLog.w("SettingsRepository", "Ignoring unknown codec value: $value")
            return
        }
        dataStore.edit { it[SettingsPreferenceKeys.DEFAULT_CODEC] = validated }
    }

    suspend fun updateProxyEnabled(enabled: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.PROXY_ENABLED] = enabled }
    }

    suspend fun getFavoriteEffects(): Set<String> {
        return data.map { it[SettingsPreferenceKeys.FAVORITE_EFFECTS] ?: emptySet() }.first()
    }

    suspend fun toggleFavoriteEffect(effectType: String) {
        dataStore.edit { prefs ->
            val current = prefs[SettingsPreferenceKeys.FAVORITE_EFFECTS] ?: emptySet()
            prefs[SettingsPreferenceKeys.FAVORITE_EFFECTS] = if (effectType in current) {
                current - effectType
            } else {
                current + effectType
            }
        }
    }

    suspend fun addRecentEffect(effectType: String) {
        dataStore.edit { prefs ->
            val current = (prefs[SettingsPreferenceKeys.RECENT_EFFECTS] ?: "")
                .split(",")
                .filter { it.isNotBlank() && it != effectType }
            val updated = (listOf(effectType) + current).take(20)
            prefs[SettingsPreferenceKeys.RECENT_EFFECTS] = updated.joinToString(",")
        }
    }

    suspend fun updateEditorMode(mode: String) {
        val normalized = when (mode) {
            "Easy", "Pro" -> mode
            else -> return
        }
        dataStore.edit { it[SettingsPreferenceKeys.EDITOR_MODE] = normalized }
    }

    suspend fun updateHapticEnabled(enabled: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun getRecentEffects(): List<String> {
        return data.map { prefs ->
            (prefs[SettingsPreferenceKeys.RECENT_EFFECTS] ?: "")
                .split(",")
                .filter { it.isNotBlank() }
        }.first()
    }

    suspend fun updateShowWaveforms(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.SHOW_WAVEFORMS] = value }
    }

    suspend fun updateDefaultTrackHeight(value: Int) {
        dataStore.edit { it[SettingsPreferenceKeys.DEFAULT_TRACK_HEIGHT] = value.coerceIn(48, 120) }
    }

    suspend fun updateSnapToBeat(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.SNAP_TO_BEAT] = value }
    }

    suspend fun updateSnapToMarker(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.SNAP_TO_MARKER] = value }
    }

    suspend fun updateThumbnailCacheSize(value: Int) {
        dataStore.edit { it[SettingsPreferenceKeys.THUMBNAIL_CACHE_SIZE_MB] = value.coerceIn(32, 512) }
    }

    suspend fun clearThumbnailCacheSize() {
        dataStore.edit { it.remove(SettingsPreferenceKeys.THUMBNAIL_CACHE_SIZE_MB) }
    }

    suspend fun updateDefaultExportQuality(value: String) {
        val validated = try { ExportQuality.valueOf(value).name } catch (_: IllegalArgumentException) { return }
        dataStore.edit { it[SettingsPreferenceKeys.DEFAULT_EXPORT_QUALITY] = validated }
    }

    suspend fun updateAiModelWifiOnly(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.AI_MODEL_WIFI_ONLY] = value }
    }

    /** Blank follows the app's language. Anything Whisper doesn't know is ignored. */
    suspend fun updateTranscriptionLanguage(value: String) {
        if (!WhisperLanguages.isValidPreference(value)) return
        dataStore.edit { it[SettingsPreferenceKeys.TRANSCRIPTION_LANGUAGE] = WhisperLanguages.normalize(value) }
    }

    suspend fun updateIncludeDiagnosticTimelineShape(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.INCLUDE_DIAGNOSTIC_TIMELINE_SHAPE] = value }
    }

    suspend fun updateIncludeDiagnosticRawErrorText(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.INCLUDE_DIAGNOSTIC_RAW_ERROR_TEXT] = value }
    }

    suspend fun updateIncludeDiagnosticHeapDump(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.INCLUDE_DIAGNOSTIC_HEAP_DUMP] = value }
    }

    suspend fun updateAppearanceMode(value: AppearanceMode) {
        dataStore.edit { it[SettingsPreferenceKeys.APPEARANCE_MODE] = value.name }
    }


    suspend fun updateMediaPipeConsentVersion(value: Int) {
        dataStore.edit { it[SettingsPreferenceKeys.MEDIA_PIPE_CONSENT_VERSION] = value.coerceAtLeast(0) }
    }

    suspend fun updateOneHandedMode(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.ONE_HANDED_MODE] = value }
    }

    suspend fun updateDesktopOverride(value: DesktopOverride) {
        dataStore.edit { it[SettingsPreferenceKeys.DESKTOP_OVERRIDE] = value.name }
    }

    suspend fun updateAcoustIdKey(value: String) {
        // Trim + cap to a sane length so corrupt pastes can't blow up the
        // DataStore file.
        val sanitised = value.trim().take(64)
        dataStore.edit { it[SettingsPreferenceKeys.ACOUSTID_KEY] = sanitised }
    }

    suspend fun updateThemePreset(value: ArkThemePreset) {
        dataStore.edit { it[SettingsPreferenceKeys.THEME_PRESET] = value.name }
    }

    suspend fun updateLiveEngine(value: ArkLiveEngine) {
        dataStore.edit { it[SettingsPreferenceKeys.LIVE_ENGINE] = value.name }
    }

    suspend fun updateLiveQuality(value: ArkLiveQuality) {
        dataStore.edit { it[SettingsPreferenceKeys.LIVE_QUALITY] = value.name }
    }

    suspend fun updateAnimatedBorders(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.ANIMATED_BORDERS] = value }
    }

    suspend fun updateProUnlocked(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.PRO_UNLOCKED] = value }
    }

    suspend fun updateAccentOverrideHex(value: String) {
        dataStore.edit { it[SettingsPreferenceKeys.ACCENT_OVERRIDE_HEX] = value.trim().take(9) }
    }

    suspend fun updateGlassIntensity(value: Float) {
        dataStore.edit { it[SettingsPreferenceKeys.GLASS_INTENSITY] = value.coerceIn(0f, 1f) }
    }

    suspend fun updateBlurStrength(value: Float) {
        dataStore.edit { it[SettingsPreferenceKeys.BLUR_STRENGTH] = value.coerceIn(0f, 1f) }
    }

    suspend fun updateCornerStyle(value: ArkCornerStyle) {
        dataStore.edit { it[SettingsPreferenceKeys.CORNER_STYLE] = value.name }
    }

    suspend fun updateReduceTransparency(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.REDUCE_TRANSPARENCY] = value }
    }

    suspend fun updateAnimationLevel(value: ArkAnimationLevel) {
        dataStore.edit { it[SettingsPreferenceKeys.ANIMATION_LEVEL] = value.name }
    }

    suspend fun updateHapticStrength(value: ArkHapticStrength) {
        dataStore.edit { it[SettingsPreferenceKeys.HAPTIC_STRENGTH] = value.name }
        dataStore.edit { it[SettingsPreferenceKeys.HAPTIC_ENABLED] = value != ArkHapticStrength.OFF }
    }

    suspend fun updateUiSoundsEnabled(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.UI_SOUNDS_ENABLED] = value }
    }

    suspend fun updateHandedness(value: ArkHandedness) {
        dataStore.edit { it[SettingsPreferenceKeys.HANDEDNESS] = value.name }
    }

    suspend fun updateShowDockLabels(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.SHOW_DOCK_LABELS] = value }
    }

    suspend fun updatePinnedDockTools(value: String) {
        dataStore.edit { it[SettingsPreferenceKeys.PINNED_DOCK_TOOLS] = value.trim().ifBlank { AppSettings.DEFAULT_PINNED_DOCK_TOOLS } }
    }

    suspend fun updateUiDensity(value: ArkUiDensity) {
        dataStore.edit { it[SettingsPreferenceKeys.UI_DENSITY] = value.name }
    }

    suspend fun updateDefaultPhotoDurationMs(value: Long) {
        dataStore.edit { it[SettingsPreferenceKeys.DEFAULT_PHOTO_DURATION_MS] = value.coerceIn(500L, 15_000L) }
    }

    suspend fun updateDefaultTransitionType(value: String) {
        dataStore.edit { it[SettingsPreferenceKeys.DEFAULT_TRANSITION_TYPE] = value.trim().ifBlank { "NONE" } }
    }

    suspend fun updateSnappingEnabled(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.SNAPPING_ENABLED] = value }
    }

    suspend fun updateKeepScreenOn(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.KEEP_SCREEN_ON] = value }
    }

    suspend fun updateConfirmBeforeDelete(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.CONFIRM_BEFORE_DELETE] = value }
    }

    suspend fun updateUndoLimit(value: Int) {
        dataStore.edit { it[SettingsPreferenceKeys.UNDO_LIMIT] = value.coerceIn(10, 200) }
    }

    suspend fun updateDefaultExportPreset(value: String) {
        dataStore.edit { it[SettingsPreferenceKeys.DEFAULT_EXPORT_PRESET] = value.trim().ifBlank { "REELS" } }
    }

    suspend fun updateExportFileNamePattern(value: String) {
        dataStore.edit { it[SettingsPreferenceKeys.EXPORT_FILENAME_PATTERN] = value.trim().take(64).ifBlank { "ARK_{date}_{time}" } }
    }

    suspend fun updateExportSaveFolder(value: String) {
        dataStore.edit { it[SettingsPreferenceKeys.EXPORT_SAVE_FOLDER] = value.trim().take(96).ifBlank { "Movies/ARKEditor" } }
    }

    suspend fun updateExportWatermarkEnabled(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.EXPORT_WATERMARK_ENABLED] = value }
    }

    suspend fun updateExportFinishNotification(value: Boolean) {
        dataStore.edit { it[SettingsPreferenceKeys.EXPORT_FINISH_NOTIFICATION] = value }
    }

    suspend fun updateCacheLimitMb(value: Int) {
        dataStore.edit { it[SettingsPreferenceKeys.CACHE_LIMIT_MB] = value.coerceIn(64, 4096) }
    }

    suspend fun toggleFavoritePrompt(promptId: String) {
        dataStore.edit { prefs ->
            val current = prefs[SettingsPreferenceKeys.FAVORITE_PROMPTS] ?: emptySet()
            prefs[SettingsPreferenceKeys.FAVORITE_PROMPTS] =
                if (promptId in current) current - promptId else current + promptId
        }
    }

    suspend fun toggleFavoriteTemplate(templateId: String) {
        dataStore.edit { prefs ->
            val current = prefs[SettingsPreferenceKeys.FAVORITE_TEMPLATES] ?: emptySet()
            prefs[SettingsPreferenceKeys.FAVORITE_TEMPLATES] =
                if (templateId in current) current - templateId else current + templateId
        }
    }

    suspend fun resetLegacyPreviewProUnlock() {
        dataStore.edit { prefs ->
            if (prefs[SettingsPreferenceKeys.PRO_RESET_V2_DONE] != true) {
                prefs[SettingsPreferenceKeys.PRO_UNLOCKED] = false
                prefs[SettingsPreferenceKeys.PRO_RESET_V2_DONE] = true
            }
        }
    }

    suspend fun resetAllSettings() {
        dataStore.edit { prefs ->
            prefs.clear()
            prefs[SettingsPreferenceKeys.PRO_UNLOCKED] = false
            prefs[SettingsPreferenceKeys.PRO_RESET_V2_DONE] = true
        }
    }

    fun latestSettingsResetReport(): SettingsResetReport? =
        resetReportStore.latestReport()
}
