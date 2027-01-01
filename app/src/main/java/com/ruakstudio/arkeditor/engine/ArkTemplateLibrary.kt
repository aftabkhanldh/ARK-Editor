package com.ruakstudio.arkeditor.engine

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.ruakstudio.arkeditor.model.AspectRatio
import com.ruakstudio.arkeditor.model.Clip
import com.ruakstudio.arkeditor.model.Effect
import com.ruakstudio.arkeditor.model.EffectType
import com.ruakstudio.arkeditor.model.Project
import com.ruakstudio.arkeditor.model.Resolution
import com.ruakstudio.arkeditor.model.TextAnimation
import com.ruakstudio.arkeditor.model.TextOverlay
import com.ruakstudio.arkeditor.model.Track
import com.ruakstudio.arkeditor.model.TrackType
import com.ruakstudio.arkeditor.model.Transition
import com.ruakstudio.arkeditor.model.TransitionType
import org.json.JSONObject
import java.util.UUID

data class ArkTemplateSlot(
    val index: Int,
    val label: String,
    val durationMs: Long,
)

data class ArkTemplateText(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val y: Float,
    val style: String,
)

data class ArkBuiltInTemplate(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val aspectRatio: AspectRatio,
    val transitionType: TransitionType,
    val transitionDurationMs: Long,
    val effectType: EffectType?,
    val effectIntensity: Float,
    val filterPresetId: String,
    val slots: List<ArkTemplateSlot>,
    val texts: List<ArkTemplateText>,
) {
    val totalDurationMs: Long get() = slots.sumOf { it.durationMs }
}

object ArkTemplateLibrary {

    fun load(context: Context): List<ArkBuiltInTemplate> = runCatching {
        val raw = context.assets.open("templates/templates.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val arr = root.getJSONArray("templates")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val ratio = if (o.optString("aspectRatio") == "16:9") AspectRatio.RATIO_16_9 else AspectRatio.RATIO_9_16
                val trans = runCatching { TransitionType.valueOf(o.optString("transitionType", "DISSOLVE")) }
                    .getOrDefault(TransitionType.DISSOLVE)
                val effect = o.optString("effectType").takeIf { it.isNotBlank() }?.let { ename ->
                    runCatching { EffectType.valueOf(ename) }.getOrNull()
                }
                val slotsArr = o.getJSONArray("slots")
                val slots = buildList {
                    for (j in 0 until slotsArr.length()) {
                        val s = slotsArr.getJSONObject(j)
                        add(ArkTemplateSlot(s.getInt("index"), s.getString("label"), s.getLong("durationMs")))
                    }
                }
                val textsArr = o.getJSONArray("texts")
                val texts = buildList {
                    for (j in 0 until textsArr.length()) {
                        val t = textsArr.getJSONObject(j)
                        add(
                            ArkTemplateText(
                                text = t.getString("text"),
                                startMs = t.getLong("startMs"),
                                endMs = t.getLong("endMs"),
                                y = t.optDouble("y", 0.5).toFloat(),
                                style = t.optString("style", "title"),
                            ),
                        )
                    }
                }
                add(
                    ArkBuiltInTemplate(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        category = o.getString("category"),
                        description = o.optString("description", ""),
                        aspectRatio = ratio,
                        transitionType = trans,
                        transitionDurationMs = o.optLong("transitionDurationMs", 450L).coerceAtLeast(100L),
                        effectType = effect,
                        effectIntensity = o.optDouble("effectIntensity", 0.45).toFloat().coerceIn(0f, 1f),
                        filterPresetId = o.optString("filterPresetId", ""),
                        slots = slots,
                        texts = texts,
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    /**
     * Build a real, fully editable [Project] + [AutoSaveState] from a template and user-selected URIs.
     * Short video clips loop cleanly (repeated slices) to fill the slot duration; long clips trim to fit.
     */
    fun buildProjectFromTemplate(
        context: Context,
        template: ArkBuiltInTemplate,
        selectedUris: List<Uri>,
    ): Pair<Project, AutoSaveState> {
        require(selectedUris.isNotEmpty()) { "Select at least one media file" }
        val projectId = UUID.randomUUID().toString()
        val lookEffects = ArkFilterPresets.all.firstOrNull { it.id == template.filterPresetId }?.toEffects().orEmpty()
        val templateEffect = template.effectType?.let {
            listOf(Effect(type = it, params = mapOf("intensity" to template.effectIntensity)))
        }.orEmpty()
        val combinedEffects = lookEffects + templateEffect

        val clips = mutableListOf<Clip>()
        var cursorMs = 0L
        template.slots.forEachIndexed { idx, slot ->
            val uri = selectedUris[idx % selectedUris.size]
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
            val isImage = mime.startsWith("image/")
            val sourceDurationMs = if (isImage) {
                slot.durationMs
            } else {
                probeDurationMs(context, uri).coerceAtLeast(500L)
            }

            var remaining = slot.durationMs
            var firstSlice = true
            while (remaining > 0L) {
                val takeMs = if (isImage) remaining else minOf(remaining, sourceDurationMs)
                val transition = if (firstSlice && idx > 0) {
                    Transition(
                        type = template.transitionType,
                        durationMs = minOf(template.transitionDurationMs, takeMs / 2).coerceAtLeast(100L),
                    )
                } else null
                clips += Clip(
                    sourceUri = uri,
                    sourceDurationMs = if (isImage) takeMs else sourceDurationMs,
                    timelineStartMs = cursorMs,
                    trimStartMs = 0L,
                    trimEndMs = takeMs,
                    effects = combinedEffects,
                    headTransition = transition,
                    fillFrame = true,
                    name = slot.label,
                )
                cursorMs += takeMs
                remaining -= takeMs
                firstSlice = false
                if (isImage) break
            }
        }

        val textOverlays = template.texts.mapIndexed { i, t ->
            TextOverlay(
                text = t.text,
                fontFamily = "sans-serif",
                fontSize = if (t.style == "title") 54f else 38f,
                color = if (t.style == "accent") 0xFFFFD08AL else 0xFFFFFFFFL,
                bold = true,
                positionX = 0.5f,
                positionY = t.y,
                startTimeMs = t.startMs,
                endTimeMs = t.endMs.coerceAtMost(cursorMs.coerceAtLeast(1000L)),
                animationIn = TextAnimation.FADE,
                animationOut = TextAnimation.FADE,
                shadowColor = 0xAA000000L,
                shadowBlur = 10f,
                shadowOffsetY = 3f,
                templateId = "${template.id}_text_$i",
            )
        }

        val videoTrack = Track(
            type = TrackType.VIDEO,
            clips = clips,
            index = 0,
        )
        val project = Project(
            id = projectId,
            name = template.name,
            aspectRatio = template.aspectRatio,
            frameRate = 30,
            resolution = Resolution.FHD_1080P,
            durationMs = cursorMs,
            templateId = template.id,
        )
        val state = AutoSaveState(
            projectId = projectId,
            tracks = listOf(videoTrack),
            textOverlays = textOverlays,
        )
        return project to state
    }

    private fun probeDurationMs(context: Context, uri: Uri): Long {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, uri)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 3_000L
        } catch (_: Exception) {
            3_000L
        } finally {
            runCatching { mmr.release() }
        }
    }
}
