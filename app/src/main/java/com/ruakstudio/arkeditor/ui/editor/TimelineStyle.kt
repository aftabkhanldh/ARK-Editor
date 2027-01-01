package com.ruakstudio.arkeditor.ui.editor

import com.ruakstudio.arkeditor.ui.theme.ClearCutAccents
import androidx.compose.ui.graphics.Color
import com.ruakstudio.arkeditor.model.TrackType

internal fun trackAccentColor(trackType: TrackType): Color = when (trackType) {
    TrackType.VIDEO -> ClearCutAccents.Blue
    TrackType.AUDIO -> ClearCutAccents.Green
    TrackType.OVERLAY -> ClearCutAccents.Peach
    TrackType.TEXT -> ClearCutAccents.Mauve
    TrackType.ADJUSTMENT -> ClearCutAccents.Yellow
}
