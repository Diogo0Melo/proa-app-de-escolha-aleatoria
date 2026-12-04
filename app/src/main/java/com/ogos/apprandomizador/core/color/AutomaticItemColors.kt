package com.ogos.apprandomizador.core.color

import com.ogos.apprandomizador.core.entropy.EntropySource
import kotlin.math.abs

class AutomaticItemColors(
    private val entropySource: EntropySource,
) {
    private val startIndices = mutableMapOf<ItemColorStrategy, Int>()

    fun resetSequence() = startIndices.clear()

    /**
     * Sorteia uma cor viva (saturação e brilho entre 0.6 e 1.0) em ARGB `Long`.
     */
    private fun randomColor(): Long {
        val hue = entropySource.fallbackNextInt(360).toFloat()
        val saturation = 0.6f + entropySource.fallbackNextInt(41) / 100f
        val brightness = 0.6f + entropySource.fallbackNextInt(41) / 100f
        return hsvToArgb(hue, saturation, brightness)
    }

    fun nextColor(
        strategy: ItemColorStrategy,
        existingColors: List<Long>,
        reservedColors: List<Long> = emptyList(),
    ): Long {
        if (strategy == ItemColorStrategy.RANDOM) return randomColor()
        val palette = strategy.palette
        val startIndex = startIndices.getOrPut(strategy) { entropySource.fallbackNextInt(palette.size) }
        val index = (startIndex + existingColors.size) % palette.size
        if (strategy == ItemColorStrategy.MULTICOLOR) {
            val used = (existingColors + reservedColors).toSet()
            return (palette.indices).asSequence().map { palette[(index + it) % palette.size] }
                .firstOrNull { it !in used } ?: palette[index]
        }
        return palette[index]
    }

    companion object {
        fun hsvToArgb(hue: Float, saturation: Float, value: Float): Long {
            val h = ((hue % 360f) + 360f) % 360f
            val s = saturation.coerceIn(0f, 1f)
            val v = value.coerceIn(0f, 1f)
            val c = v * s
            val x = c * (1f - abs((h / 60f) % 2f - 1f))
            val m = v - c
            val (r1, g1, b1) = when {
                h < 60f -> Triple(c, x, 0f)
                h < 120f -> Triple(x, c, 0f)
                h < 180f -> Triple(0f, c, x)
                h < 240f -> Triple(0f, x, c)
                h < 300f -> Triple(x, 0f, c)
                else -> Triple(c, 0f, x)
            }
            val r = ((r1 + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val g = ((g1 + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val b = ((b1 + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
            return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
        }

        fun argbToHsv(argb: Long): Triple<Float, Float, Float> {
            val v = argb and 0xFFFFFFFFL
            val r = ((v shr 16) and 0xFF) / 255f
            val g = ((v shr 8) and 0xFF) / 255f
            val b = (v and 0xFF) / 255f
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            val delta = max - min
            val hue = if (delta == 0f) {
                0f
            } else {
                val raw = when (max) {
                    r -> 60f * (((g - b) / delta) % 6f)
                    g -> 60f * (((b - r) / delta) + 2f)
                    else -> 60f * (((r - g) / delta) + 4f)
                }
                if (raw < 0f) raw + 360f else raw
            }
            val saturation = if (max == 0f) 0f else delta / max
            return Triple(hue, saturation, max)
        }
    }
}
