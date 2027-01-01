package com.ruakstudio.arkeditor.engine

import android.media.MediaCodecList
import com.ruakstudio.arkeditor.model.Resolution
import com.ruakstudio.arkeditor.model.VideoCodec

/**
 * Phase 10 streamlined quick export presets with bitrate-based file size/time
 * estimation and real device hardware-encoder capability checks.
 */
data class ArkQuickExportPreset(
    val id: String,
    val label: String,
    val resolution: Resolution,
    val fps: Int,
    val videoBitrateMbps: Float,
    val audioBitrateKbps: Int,
    val codec: VideoCodec,
) {
    fun estimateSizeBytes(durationMs: Long): Long {
        val sec = (durationMs.coerceAtLeast(1_000L)) / 1000.0
        val totalBitsPerSec = videoBitrateMbps * 1_000_000.0 + audioBitrateKbps * 1_000.0
        return ((totalBitsPerSec / 8.0) * sec).toLong()
    }

    fun estimateRenderSeconds(durationMs: Long): Int {
        val sec = (durationMs.coerceAtLeast(1_000L)) / 1000.0
        val factor = when (resolution) {
            Resolution.UHD_4K -> 1.8
            Resolution.QHD_1440P -> 1.25
            Resolution.FHD_1080P -> 0.85
            Resolution.HD_720P -> 0.55
            Resolution.SD_480P -> 0.35
        }
        return (sec * factor).toInt().coerceAtLeast(3)
    }
}

object ArkQuickExportPresets {
    val all: List<ArkQuickExportPreset> = listOf(
        ArkQuickExportPreset("WHATSAPP", "WhatsApp Status", Resolution.HD_720P, 30, 4.5f, 128, VideoCodec.H264),
        ArkQuickExportPreset("REELS", "Reels", Resolution.FHD_1080P, 30, 10.0f, 192, VideoCodec.H264),
        ArkQuickExportPreset("SHORTS", "Shorts", Resolution.FHD_1080P, 60, 12.0f, 192, VideoCodec.H264),
        ArkQuickExportPreset("TIKTOK", "TikTok", Resolution.FHD_1080P, 30, 9.0f, 192, VideoCodec.H264),
        ArkQuickExportPreset("YOUTUBE", "YouTube", Resolution.FHD_1080P, 60, 16.0f, 256, VideoCodec.H264),
    )

    fun isCodecSupported(codec: VideoCodec): Boolean {
        val mime = when (codec) {
            VideoCodec.H264 -> "video/avc"
            VideoCodec.HEVC -> "video/hevc"
            VideoCodec.AV1 -> "video/av01"
            VideoCodec.VP9 -> "video/x-vnd.on2.vp9"
        }
        return runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
            }
        }.getOrDefault(codec == VideoCodec.H264)
    }
}
