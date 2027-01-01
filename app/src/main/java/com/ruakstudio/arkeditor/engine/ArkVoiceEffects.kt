package com.ruakstudio.arkeditor.engine

import com.ruakstudio.arkeditor.model.AudioEffect
import com.ruakstudio.arkeditor.model.AudioEffectType

/**
 * Phase 5B voice effect presets mapped directly onto the existing real
 * [AudioEffectsEngine] DSP chain so preview and export stay identical.
 */
data class ArkVoiceEffectPreset(
    val id: String,
    val name: String,
    val description: String,
    val effects: List<AudioEffect>,
)

object ArkVoiceEffects {
    val all: List<ArkVoiceEffectPreset> = listOf(
        ArkVoiceEffectPreset(
            id = "robot",
            name = "Robot",
            description = "Metallic robotic voice modulation",
            effects = listOf(
                AudioEffect(type = AudioEffectType.FLANGER, params = mapOf("rate" to 4.5f, "depth" to 0.9f, "feedback" to 0.72f, "wetDry" to 0.75f)),
                AudioEffect(type = AudioEffectType.BAND_PASS, params = mapOf("frequency" to 1200f, "bandwidth" to 2.0f)),
            ),
        ),
        ArkVoiceEffectPreset(
            id = "deep",
            name = "Deep",
            description = "Lower pitch cinematic voice",
            effects = listOf(
                AudioEffect(type = AudioEffectType.PITCH_SHIFT, params = mapOf("semitones" to -4.5f, "cents" to 0f)),
                AudioEffect(type = AudioEffectType.COMPRESSOR, params = mapOf("threshold" to -18f, "ratio" to 3.5f, "attack" to 12f, "release" to 120f, "knee" to 4f, "makeupGain" to 2f)),
            ),
        ),
        ArkVoiceEffectPreset(
            id = "high",
            name = "High",
            description = "Brighter raised-pitch voice",
            effects = listOf(
                AudioEffect(type = AudioEffectType.PITCH_SHIFT, params = mapOf("semitones" to 5.0f, "cents" to 0f)),
            ),
        ),
        ArkVoiceEffectPreset(
            id = "echo",
            name = "Echo",
            description = "Rhythmic slapback echo repeat",
            effects = listOf(
                AudioEffect(type = AudioEffectType.DELAY, params = mapOf("delayMs" to 320f, "feedback" to 0.48f, "wetDry" to 0.42f, "pingPong" to 0.5f)),
            ),
        ),
        ArkVoiceEffectPreset(
            id = "reverb",
            name = "Reverb",
            description = "Spacious hall ambience",
            effects = listOf(
                AudioEffect(type = AudioEffectType.REVERB, params = mapOf("roomSize" to 0.78f, "damping" to 0.38f, "wetDry" to 0.45f, "preDelay" to 25f, "decay" to 2.8f)),
            ),
        ),
        ArkVoiceEffectPreset(
            id = "radio",
            name = "Radio",
            description = "Broadcast AM/FM radio tone",
            effects = listOf(
                AudioEffect(type = AudioEffectType.BAND_PASS, params = mapOf("frequency" to 1600f, "bandwidth" to 1.8f)),
                AudioEffect(type = AudioEffectType.COMPRESSOR, params = mapOf("threshold" to -22f, "ratio" to 6f, "attack" to 4f, "release" to 80f, "knee" to 3f, "makeupGain" to 4f)),
            ),
        ),
        ArkVoiceEffectPreset(
            id = "telephone",
            name = "Telephone",
            description = "Narrow-band vintage phone line",
            effects = listOf(
                AudioEffect(type = AudioEffectType.HIGH_PASS, params = mapOf("frequency" to 420f, "resonance" to 0.8f)),
                AudioEffect(type = AudioEffectType.LOW_PASS, params = mapOf("frequency" to 3100f, "resonance" to 0.8f)),
            ),
        ),
    )

    fun byId(id: String): ArkVoiceEffectPreset? = all.firstOrNull { it.id == id }
}
