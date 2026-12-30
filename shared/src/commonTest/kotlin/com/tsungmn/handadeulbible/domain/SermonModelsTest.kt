package com.tsungmn.handadeulbible.domain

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
}
