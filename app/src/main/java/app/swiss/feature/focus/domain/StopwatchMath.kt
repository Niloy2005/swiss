package app.swiss.feature.focus.domain

import java.util.Locale

enum class LapTag(val label: String) {
    FASTEST("FASTEST"),
    SLOWEST("SLOWEST"),
}

data class StopwatchLap(
    val number: Int,
    val splitMs: Long,
    val totalMs: Long,
    val tag: LapTag?,
)

object StopwatchMath {

    fun formatCentis(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val totalCentis = safe / 10L
        val centis = totalCentis % 100L
        val totalSeconds = totalCentis / 100L
        val seconds = totalSeconds % 60L
        val minutes = totalSeconds / 60L
        return String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
    }

    /**
     * Converts chronological cumulative lap totals into reverse-chronological [StopwatchLap] rows,
     * tagging fastest and slowest splits when there are at least 2 laps with distinct splits.
     */
    fun buildLaps(cumulativeTotalsMs: List<Long>): List<StopwatchLap> {
        if (cumulativeTotalsMs.isEmpty()) return emptyList()
        var prev = 0L
        val raw = cumulativeTotalsMs.mapIndexed { idx, total ->
            val split = (total - prev).coerceAtLeast(0L)
            prev = total
            Triple(idx + 1, split, total)
        }

        val minSplit = raw.minOf { it.second }
        val maxSplit = raw.maxOf { it.second }
        val markExtremes = raw.size >= 2 && minSplit != maxSplit

        var fastestMarked = false
        var slowestMarked = false
        val tagged = raw.map { (num, split, total) ->
            val tag = when {
                markExtremes && !fastestMarked && split == minSplit -> {
                    fastestMarked = true
                    LapTag.FASTEST
                }
                markExtremes && !slowestMarked && split == maxSplit -> {
                    slowestMarked = true
                    LapTag.SLOWEST
                }
                else -> null
            }
            StopwatchLap(number = num, splitMs = split, totalMs = total, tag = tag)
        }
        return tagged.asReversed()
    }

    fun encodeLaps(cumulativeTotalsMs: List<Long>): String =
        cumulativeTotalsMs.joinToString(",")

    fun decodeLaps(raw: String?): List<Long> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(',').mapNotNull { it.trim().toLongOrNull() }
    }
}
