package com.puretube.android.util

import java.util.Locale
import kotlin.math.abs

object Formatters {

    private val videoIdPatterns = listOf(
        Regex("""(?:youtube\.com/watch\?(?:.*&)?v=)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtu\.be/)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/shorts/)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/live/)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/embed/)([A-Za-z0-9_-]{11})""")
    )

    fun extractVideoId(input: String?): String? {
        if (input.isNullOrBlank()) return null
        val trimmed = input.trim()
        if (trimmed.matches(Regex("""^[A-Za-z0-9_-]{11}$"""))) {
            return trimmed
        }
        for (pattern in videoIdPatterns) {
            val match = pattern.find(trimmed)
            if (match != null) {
                return match.groupValues[1]
            }
        }
        return null
    }

    fun buildWatchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

    fun formatDuration(seconds: Long): String {
        if (seconds < 0) return "LIVE"
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    fun formatDurationMs(millis: Long): String {
        if (millis <= 0L) return "0:00"
        return formatDuration(millis / 1000L)
    }

    fun formatViews(count: Long): String {
        if (count < 0) return ""
        return when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1fB lượt xem", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.1fM lượt xem", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1fK lượt xem", count / 1_000.0)
            else -> "$count lượt xem"
        }
    }

    fun formatSubscribers(count: Long): String {
        if (count < 0) return ""
        return when {
            count >= 1_000_000L -> String.format(Locale.US, "%.2fM người đăng ký", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1fK người đăng ký", count / 1_000.0)
            else -> "$count người đăng ký"
        }
    }

    fun formatCompactCount(count: Long): String {
        if (count < 0) return ""
        return when {
            count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }

    fun parseResolutionHeight(resolution: String?): Int {
        if (resolution.isNullOrBlank()) return 0
        val digits = Regex("""(\d+)p""").find(resolution)?.groupValues?.getOrNull(1)
        return digits?.toIntOrNull() ?: 0
    }

    fun selectBestQualityIndex(availableHeights: List<Int>, preferredHeight: Int): Int {
        if (availableHeights.isEmpty()) return -1
        if (preferredHeight <= 0) {
            // Auto: prefer 720p or closest below/equal 1080p
            val ideal = availableHeights.indexOfFirst { it in 720..1080 }
            if (ideal >= 0) return ideal
            return 0
        }
        val exact = availableHeights.indexOfFirst { it == preferredHeight }
        if (exact >= 0) return exact
        return availableHeights.indices.minByOrNull { abs(availableHeights[it] - preferredHeight) } ?: 0
    }
}
