package com.puretube.android

import com.puretube.android.data.model.SponsorCategory
import com.puretube.android.data.sponsorblock.SponsorBlockClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SponsorBlockClientTest {

    @Test
    fun parseSegmentsJson_parsesValidSegmentsAndSortsByStart() {
        val json = """
            [
              {"UUID": "seg-2", "category": "outro", "segment": [300.5, 320.0]},
              {"UUID": "seg-1", "category": "sponsor", "segment": [15.0, 45.5]},
              {"UUID": "seg-invalid", "category": "unknown_cat", "segment": [10.0, 20.0]}
            ]
        """.trimIndent()

        val parsed = SponsorBlockClient.parseSegmentsJson(json)
        assertEquals(2, parsed.size)
        assertEquals("seg-1", parsed[0].uuid)
        assertEquals(SponsorCategory.SPONSOR, parsed[0].category)
        assertEquals(15_000L, parsed[0].startMs)
        assertEquals(45_500L, parsed[0].endMs)
        assertEquals("seg-2", parsed[1].uuid)
        assertEquals(SponsorCategory.OUTRO, parsed[1].category)
    }

    @Test
    fun findActiveSegment_respectsCategoryAndAlreadySkipped() {
        val json = """
            [
              {"UUID": "s1", "category": "sponsor", "segment": [10.0, 30.0]},
              {"UUID": "s2", "category": "intro", "segment": [0.0, 8.0]}
            ]
        """.trimIndent()
        val segments = SponsorBlockClient.parseSegmentsJson(json)

        // Matches sponsor at 12s
        val match = SponsorBlockClient.findActiveSegment(
            positionMs = 12_000L,
            segments = segments,
            enabledCategories = setOf(SponsorCategory.SPONSOR),
            alreadySkippedUuids = emptySet()
        )
        assertNotNull(match)
        assertEquals("s1", match?.uuid)

        // Does not match intro when disabled
        val disabled = SponsorBlockClient.findActiveSegment(
            positionMs = 3_000L,
            segments = segments,
            enabledCategories = setOf(SponsorCategory.SPONSOR),
            alreadySkippedUuids = emptySet()
        )
        assertNull(disabled)

        // Does not re-trigger already skipped segment
        val alreadySkipped = SponsorBlockClient.findActiveSegment(
            positionMs = 15_000L,
            segments = segments,
            enabledCategories = setOf(SponsorCategory.SPONSOR),
            alreadySkippedUuids = setOf("s1")
        )
        assertNull(alreadySkipped)
    }
}
