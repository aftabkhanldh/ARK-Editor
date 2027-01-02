package com.ruakstudio.arkeditor.engine

import com.ruakstudio.arkeditor.model.EffectType

/** Runtime rules shared by the preview composition builder and its tests. */
internal object PreviewRenderPolicy {
    /** Single-input transitions are an export effect, not a live-preview effect. */
    fun includesTransitions(previewMode: Boolean): Boolean = !previewMode

    /** Background removal and heavy multi-tap blur are omitted from the interactive GL graph (blur previews live via RenderEffect / soft haze; full GLSL runs on export). */
    fun includesEffect(effectType: EffectType, previewMode: Boolean): Boolean =
        !previewMode || (effectType != EffectType.BG_REMOVAL && effectType != EffectType.GAUSSIAN_BLUR)
}
