package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.model.ChapterSermonLink
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.model.formatDurationMs
import kotlin.test.Test
import kotlin.test.assertEquals

class SermonModelsTest {

    @Test
    fun formatDurationMsHandlesMinutesHoursAndNegative() {
        assertEquals("00:00", formatDurationMs(-100L))
        assertEquals("00:00", formatDurationMs(0L))
        assertEquals("00:42", formatDurationMs(42_000L))
        assertEquals("12:05", formatDurationMs((12 * 60 + 5) * 1000L))
        assertEquals("1:02:03", formatDurationMs((3600 + 120 + 3) * 1000L))
    }

    @Test
    fun worshipTypeDefaultsAreSundayAndCell() {
        assertEquals(listOf("SUNDAY", "CELL"), WorshipType.DEFAULTS.map { it.code })
        assertEquals(listOf("주일예배", "구역예배"), WorshipType.DEFAULTS.map { it.label })
    }

    @Test
    fun worshipTypeFromCodeSupportsCustomLegacyAndDefaultFallback() {
        val youth = WorshipType.custom("청년예배")
        assertEquals(WorshipType.SUNDAY, WorshipType.fromCode("SUNDAY"))
        assertEquals(WorshipType.CELL, WorshipType.fromCode("CELL"))
        assertEquals(youth, WorshipType.fromCode("청년예배", listOf(youth)))
        assertEquals("수요예배", WorshipType.fromCode("WEDNESDAY").label)
        assertEquals(WorshipType.SUNDAY, WorshipType.fromCode(""))
        assertEquals(WorshipType.SUNDAY, WorshipType.fromCode(null))
        assertEquals("금요철야", WorshipType.fromCode("금요철야").label)
    }

    @Test
    fun chapterSermonLinkComputesAnchorAndRangeLabel() {
        val range = ChapterSermonLink("s1", "창조", null, WorshipType.SUNDAY, 0L, 0L, chapterStart = 1, verseStart = 1, verseEnd = 5)
        assertEquals(1, range.anchorVerseIn(1))
        assertEquals("1~5절", range.rangeLabel(1))

        val single = range.copy(verseStart = 16, verseEnd = 16)
        assertEquals(16, single.anchorVerseIn(1))
        assertEquals("16절", single.rangeLabel(1))

        val crossChapter = range.copy(chapterStart = 1, chapterEnd = 2, verseStart = 29, verseEnd = 1)
        assertEquals(29, crossChapter.anchorVerseIn(1))
        assertEquals(1, crossChapter.anchorVerseIn(2))
        assertEquals("1:29~2:1", crossChapter.rangeLabel(1))
        assertEquals("1:29~2:1", crossChapter.rangeLabel(2))

        val wholeChapter = range.copy(verseStart = null, verseEnd = null)
        assertEquals(null, wholeChapter.anchorVerseIn(1))
        assertEquals("1장 전체", wholeChapter.rangeLabel(1))
    }
}
