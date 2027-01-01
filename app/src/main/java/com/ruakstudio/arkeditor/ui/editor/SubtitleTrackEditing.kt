package com.ruakstudio.arkeditor.ui.editor

import com.ruakstudio.arkeditor.engine.captionTrackIds
import com.ruakstudio.arkeditor.engine.normalizeSubtitleTracks
import com.ruakstudio.arkeditor.engine.resolveSubtitleTrack
import com.ruakstudio.arkeditor.model.DEFAULT_SUBTITLE_TRACK_ID
import com.ruakstudio.arkeditor.model.SubtitleTrack
import com.ruakstudio.arkeditor.model.Track

internal val DEFAULT_SUBTITLE_TRACKS = listOf(SubtitleTrack(id = DEFAULT_SUBTITLE_TRACK_ID, name = "", isDefault = true))

/**
 * These subtitle tracks, made well formed against the captions on [tracks], with the
 * active track kept when it still exists and moved to the default track otherwise.
 */
internal fun EditorCaptionState.withSubtitleTracks(
    subtitleTracks: List<SubtitleTrack>,
    tracks: List<Track>,
): EditorCaptionState {
    val normalized = normalizeSubtitleTracks(subtitleTracks, tracks.captionTrackIds())
    val active = normalized.resolveSubtitleTrack(activeSubtitleTrackId)?.id ?: DEFAULT_SUBTITLE_TRACK_ID
    return copy(subtitleTracks = normalized, activeSubtitleTrackId = active)
}
