package com.ruakstudio.arkeditor.engine

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Original procedural WAV sound-effects generator (zero copyrighted audio;
 * 100% mathematically synthesized on-device at 44.1 kHz, 16-bit mono PCM).
 */
object ArkSfxGenerator {

    enum class SfxType(val id: String, val displayName: String, val category: String, val durationMs: Int) {
        WHOOSH("whoosh", "Whoosh", "Transitions", 480),
        POP("pop", "Pop", "UI & Beats", 140),
        CLICK("click", "Crisp Click", "UI & Beats", 70),
        DING("ding", "Glass Ding", "Highlights", 620),
        BASS_DROP("bass_drop", "Bass Drop", "Impact", 850),
        SWOOSH("swoosh", "Fast Swoosh", "Transitions", 340),
        SHUTTER("shutter", "Camera Shutter", "Capture", 160),
        RISER("riser", "Short Riser", "Impact", 900),
    }

    fun materialize(context: Context, type: SfxType): File {
        val dir = File(context.filesDir, "ark_sfx").apply { mkdirs() }
        val file = File(dir, "${type.id}.wav")
        if (file.exists() && file.length() > 44L) return file

        val sampleRate = 44_100
        val count = (sampleRate * type.durationMs) / 1000
        val samples = ShortArray(count)
        val rng = Random(type.id.hashCode())

        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val norm = i.toFloat() / count
            val v = when (type) {
                SfxType.WHOOSH -> {
                    val env = sin(norm * PI).toFloat()
                    val tone = sin(2.0 * PI * (180.0 + 900.0 * norm) * t).toFloat() * 0.25f
                    val noise = (rng.nextFloat() * 2f - 1f) * 0.55f
                    (tone + noise) * env * env
                }
                SfxType.SWOOSH -> {
                    val env = sin(norm * PI).toFloat()
                    val noise = (rng.nextFloat() * 2f - 1f) * 0.65f
                    val sweep = sin(2.0 * PI * (900.0 - 650.0 * norm) * t).toFloat() * 0.25f
                    (noise + sweep) * env
                }
                SfxType.POP -> {
                    val env = exp(-norm * 14f)
                    val freq = 420f - 280f * norm
                    sin(2.0 * PI * freq * t).toFloat() * env * 0.9f
                }
                SfxType.CLICK -> {
                    val env = exp(-norm * 26f)
                    val noise = (rng.nextFloat() * 2f - 1f) * 0.5f
                    val body = sin(2.0 * PI * 1800.0 * t).toFloat() * 0.5f
                    (noise + body) * env
                }
                SfxType.DING -> {
                    val env = exp(-norm * 5.2f)
                    (sin(2.0 * PI * 1046.5 * t) * 0.65 + sin(2.0 * PI * 2093.0 * t) * 0.28).toFloat() * env
                }
                SfxType.BASS_DROP -> {
                    val env = exp(-norm * 3.0f)
                    val freq = 140.0 * exp(-norm * 1.9)
                    sin(2.0 * PI * freq * t).toFloat() * env * 0.92f
                }
                SfxType.SHUTTER -> {
                    val pulse1 = exp(-((norm - 0.15f) * 28f).let { it * it })
                    val pulse2 = exp(-((norm - 0.45f) * 24f).let { it * it })
                    (rng.nextFloat() * 2f - 1f) * (pulse1 + pulse2 * 0.8f) * 0.85f
                }
                SfxType.RISER -> {
                    val env = norm * norm * (1f - (norm - 0.95f).coerceAtLeast(0f) * 20f).coerceIn(0f, 1f)
                    val freq = 180.0 + 1100.0 * norm * norm
                    (sin(2.0 * PI * freq * t).toFloat() * 0.5f + (rng.nextFloat() * 2f - 1f) * 0.25f) * env
                }
            }
            samples[i] = (v.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }

        writeWav(file, sampleRate, samples)
        return file
    }

    private fun writeWav(file: File, sampleRate: Int, samples: ShortArray) {
        val dataSize = samples.size * 2
        RandomAccessFile(file, "rw").use { raf ->
            raf.setLength(0)
            raf.writeBytes("RIFF")
            raf.writeIntLE(36 + dataSize)
            raf.writeBytes("WAVEfmt ")
            raf.writeIntLE(16)
            raf.writeShortLE(1) // PCM
            raf.writeShortLE(1) // mono
            raf.writeIntLE(sampleRate)
            raf.writeIntLE(sampleRate * 2)
            raf.writeShortLE(2)
            raf.writeShortLE(16)
            raf.writeBytes("data")
            raf.writeIntLE(dataSize)
            val bytes = ByteArray(dataSize)
            for (i in samples.indices) {
                val s = samples[i].toInt()
                bytes[i * 2] = (s and 0xFF).toByte()
                bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
            }
            raf.write(bytes)
        }
    }

    private fun RandomAccessFile.writeIntLE(v: Int) {
        write(byteArrayOf((v and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte(), ((v shr 16) and 0xFF).toByte(), ((v shr 24) and 0xFF).toByte()))
    }

    private fun RandomAccessFile.writeShortLE(v: Int) {
        write(byteArrayOf((v and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte()))
    }
}
