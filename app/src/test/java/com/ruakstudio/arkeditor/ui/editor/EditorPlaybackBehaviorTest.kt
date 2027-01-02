package com.ruakstudio.arkeditor.ui.editor

import androidx.media3.common.Player
import com.ruakstudio.arkeditor.engine.PreviewRenderPolicy
import com.ruakstudio.arkeditor.engine.buildTimelineSequenceSteps
import com.ruakstudio.arkeditor.engine.playbackSessionNeedsReset
import com.ruakstudio.arkeditor.model.Clip
import com.ruakstudio.arkeditor.model.EffectType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import android.net.FakeUri

class EditorPlaybackBehaviorTest {
    @Test
    fun livePreviewOmitsTransitionsButRetainsSupportedClipEffects() {
        assertFalse(PreviewRenderPolicy.includesTransitions(previewMode = true))
        assertTrue(PreviewRenderPolicy.includesTransitions(previewMode = false))
        assertFalse(PreviewRenderPolicy.includesEffect(EffectType.BG_REMOVAL, previewMode = true))
        assertFalse(PreviewRenderPolicy.includesEffect(EffectType.GAUSSIAN_BLUR, previewMode = true))
        assertTrue(PreviewRenderPolicy.includesEffect(EffectType.GAUSSIAN_BLUR, previewMode = false))
    }

    @Test
    fun previewSequenceRepresentsGapsAsPlayableTimelineSteps() {
        val clip = Clip(
            id = "clip",
            sourceUri = FakeUri,
            sourceDurationMs = 1_000L,
            timelineStartMs = 500L,
            trimEndMs = 1_000L,
        )

        val steps = buildTimelineSequenceSteps(listOf(clip), totalDurationMs = 2_000L)

        assertEquals(
            listOf(
                TimelineSequenceStepDescription.Gap(0L, 500L),
                TimelineSequenceStepDescription.Clip("clip", 500L, 1_000L),
                TimelineSequenceStepDescription.Gap(1_500L, 500L),
            ),
            steps.map {
                when (it) {
                    is com.ruakstudio.arkeditor.engine.TimelineSequenceStep.GapStep ->
                        TimelineSequenceStepDescription.Gap(it.timelineStartMs, it.durationMs)
                    is com.ruakstudio.arkeditor.engine.TimelineSequenceStep.ClipStep ->
                        TimelineSequenceStepDescription.Clip(it.clip.id, it.timelineStartMs, it.durationMs)
                }
            },
        )
    }

    @Test
    fun trimOutsidePreparedRangeIsRecognizedForExtendedPreview() {
        val prepared = PreparedTrimRange(startMs = 200L, endMs = 800L)
        val clip = Clip(
            id = "clip",
            sourceUri = FakeUri,
            sourceDurationMs = 2_000L,
            timelineStartMs = 0L,
            trimStartMs = 150L,
            trimEndMs = 800L,
        )

        assertTrue(trimExtendsPreparedRange(prepared, clip))
        assertFalse(trimExtendsPreparedRange(prepared, clip.copy(trimStartMs = 200L)))
    }

    @Test
    fun endedOrFailedPlaybackAlwaysRequiresAFreshPlayerSession() {
        assertTrue(
            playbackSessionNeedsReset(
                forceRestart = false,
                playbackState = Player.STATE_ENDED,
                hasPlayerError = false,
            )
        )
        assertTrue(
            playbackSessionNeedsReset(
                forceRestart = false,
                playbackState = Player.STATE_READY,
                hasPlayerError = true,
            )
        )
        assertFalse(
            playbackSessionNeedsReset(
                forceRestart = false,
                playbackState = Player.STATE_READY,
                hasPlayerError = false,
            )
        )
    }

    private sealed interface TimelineSequenceStepDescription {
        data class Gap(val startMs: Long, val durationMs: Long) : TimelineSequenceStepDescription
        data class Clip(val id: String, val startMs: Long, val durationMs: Long) : TimelineSequenceStepDescription
    }
}
