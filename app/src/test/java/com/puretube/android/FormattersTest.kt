package com.puretube.android

import com.puretube.android.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattersTest {

    @Test
    fun extractVideoId_supportsAllYouTubeUrlFormats() {
        assertEquals("dQw4w9WgXcQ", Formatters.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", Formatters.extractVideoId("https://m.youtube.com/watch?t=42&v=dQw4w9WgXcQ&feature=share"))
        assertEquals("dQw4w9WgXcQ", Formatters.extractVideoId("https://youtu.be/dQw4w9WgXcQ?si=abc123"))
        assertEquals("dQw4w9WgXcQ", Formatters.extractVideoId("https://youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", Formatters.extractVideoId("https://www.youtube.com/live/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", Formatters.extractVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", Formatters.extractVideoId("dQw4w9WgXcQ"))
        assertNull(Formatters.extractVideoId("https://example.com/not-youtube"))
        assertNull(Formatters.extractVideoId(""))
    }

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:05", Formatters.formatDuration(5))
        assertEquals("3:45", Formatters.formatDuration(225))
        assertEquals("1:05:09", Formatters.formatDuration(3909))
        assertEquals("LIVE", Formatters.formatDuration(-1))
    }

    @Test
    fun parseResolutionHeight_parsesStandardLabels() {
        assertEquals(1080, Formatters.parseResolutionHeight("1080p60"))
        assertEquals(720, Formatters.parseResolutionHeight("720p"))
        assertEquals(360, Formatters.parseResolutionHeight("360p"))
        assertEquals(0, Formatters.parseResolutionHeight("audio"))
    }

    @Test
    fun selectBestQualityIndex_picksExactOrClosestResolution() {
        val heights = listOf(1080, 720, 480, 360)
        assertEquals(1, Formatters.selectBestQualityIndex(heights, 720))
        assertEquals(0, Formatters.selectBestQualityIndex(heights, 1080))
        assertEquals(0, Formatters.selectBestQualityIndex(heights, 1440))
        assertEquals(3, Formatters.selectBestQualityIndex(heights, 240))
        assertEquals(-1, Formatters.selectBestQualityIndex(emptyList(), 720))
    }
}
