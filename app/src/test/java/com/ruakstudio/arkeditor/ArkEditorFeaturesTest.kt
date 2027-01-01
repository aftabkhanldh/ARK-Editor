package com.ruakstudio.arkeditor

import com.ruakstudio.arkeditor.engine.ArkFilterPresets
import com.ruakstudio.arkeditor.engine.ArkQuickExportPresets
import com.ruakstudio.arkeditor.engine.ArkSfxGenerator
import com.ruakstudio.arkeditor.engine.ArkTrendingShaders
import com.ruakstudio.arkeditor.engine.ArkVoiceEffects
import com.ruakstudio.arkeditor.model.EffectCategory
import com.ruakstudio.arkeditor.model.EffectType
import com.ruakstudio.arkeditor.ui.theme.ArkThemeCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArkEditorFeaturesTest {

    @Test
    fun themeCatalogProvidesFourDistinctPalettes() {
        assertEquals(4, ArkThemeCatalog.all.size)
        assertEquals(4, ArkThemeCatalog.all.map { it.preset }.distinct().size)
        assertEquals(4, ArkThemeCatalog.all.map { it.displayName }.distinct().size)
    }

    @Test
    fun trendingEffectsAndCategoriesAreComplete() {
        assertTrue("Expected at least 93 effects, got ${EffectType.entries.size}", EffectType.entries.size >= 93)
        val newCategories = setOf(
            EffectCategory.GLITCH,
            EffectCategory.RETRO,
            EffectCategory.LIGHT,
            EffectCategory.MOTION,
            EffectCategory.LENS,
            EffectCategory.ART,
            EffectCategory.ATMOSPHERE,
        )
        val newCount = EffectType.entries.count { it.category in newCategories }
        assertEquals("Expected exactly 55 new trending GPU effects", 55, newCount)
        assertTrue(EffectType.STROBE_FLASH in ArkTrendingShaders.flashSafetyEffects)
    }

    @Test
    fun filterPresetsExceedThirtyAndProduceRealEffects() {
        assertTrue("Expected 30+ filter presets, got ${ArkFilterPresets.all.size}", ArkFilterPresets.all.size >= 30)
        ArkFilterPresets.all.forEach { preset ->
            assertTrue("Preset ${preset.id} produced no effects", preset.toEffects().isNotEmpty())
        }
    }

    @Test
    fun voiceEffectsAndSfxPackAreComplete() {
        val ids = ArkVoiceEffects.all.map { it.id }.toSet()
        assertEquals(setOf("robot", "deep", "high", "echo", "reverb", "radio", "telephone"), ids)
        ArkVoiceEffects.all.forEach { assertTrue(it.effects.isNotEmpty()) }
        assertEquals(8, ArkSfxGenerator.SfxType.entries.size)
    }

    @Test
    fun quickExportPresetsCoverRequestedTargets() {
        val ids = ArkQuickExportPresets.all.map { it.id }.toSet()
        assertEquals(setOf("WHATSAPP", "REELS", "SHORTS", "TIKTOK", "YOUTUBE"), ids)
        ArkQuickExportPresets.all.forEach { preset ->
            assertTrue(preset.estimateSizeBytes(10_000L) > 0L)
            assertTrue(preset.estimateRenderSeconds(10_000L) > 0)
        }
    }

    @Test
    fun unavailablePaymentGatewayNeverUnlocksPro() {
        val result = kotlinx.coroutines.runBlocking {
            com.ruakstudio.arkeditor.engine.UnavailablePaymentGateway.purchasePro()
        }
        assertEquals(com.ruakstudio.arkeditor.engine.PurchaseResult.Unavailable, result)
    }

    @Test
    fun promptsJsonHas200EditPlanPromptsWithoutAttachVideoClaims() {
        val file = listOf(
            java.io.File("app/src/main/assets/prompts.json"),
            java.io.File("../app/src/main/assets/prompts.json"),
            java.io.File("src/main/assets/prompts.json"),
        ).firstOrNull { it.exists() } ?: error("prompts.json not found")
        val raw = file.readText()
        val lower = raw.lowercase()
        assertTrue("Must not promise attaching video to Claude", "video i attach" !in lower)
        assertTrue("Must not promise finished MP4", "finished mp4" !in lower)
        val root = org.json.JSONObject(raw)
        val cats = root.getJSONArray("categories")
        var total = 0
        for (i in 0 until cats.length()) {
            total += cats.getJSONObject(i).getJSONArray("prompts").length()
        }
        assertEquals(200, total)
    }
}
