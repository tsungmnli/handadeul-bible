package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.model.ReadingChapterCoord
import com.tsungmn.handadeulbible.domain.model.ReadingPlanCalculator
import com.tsungmn.handadeulbible.domain.model.ReadingPlanScopeOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReadingPlanCalculatorTest {

    @Test
    fun canonicalTotalsMatchStandardBibleCounts() {
        assertEquals(1189, ReadingPlanCalculator.totalChapters(ReadingPlanCalculator.bookIdsForScope(ReadingPlanScopeOption.FULL_BIBLE)))
        assertEquals(929, ReadingPlanCalculator.totalChapters(ReadingPlanCalculator.bookIdsForScope(ReadingPlanScopeOption.OLD_TESTAMENT)))
        assertEquals(260, ReadingPlanCalculator.totalChapters(ReadingPlanCalculator.bookIdsForScope(ReadingPlanScopeOption.NEW_TESTAMENT)))
        assertEquals(89, ReadingPlanCalculator.totalChapters(ReadingPlanCalculator.bookIdsForScope(ReadingPlanScopeOption.GOSPELS)))
        assertEquals(181, ReadingPlanCalculator.totalChapters(listOf(19, 20)))
    }

    @Test
    fun dailyChaptersAndDurationRoundTripCorrectly() {
        assertEquals(4, ReadingPlanCalculator.dailyChaptersForDuration(1189, 365))
        assertEquals(3, ReadingPlanCalculator.dailyChaptersForDuration(260, 90))
        assertEquals(7, ReadingPlanCalculator.dailyChaptersForDuration(181, 30))
        assertEquals(298, ReadingPlanCalculator.durationDaysForDailyChapters(1189, 4))
        assertEquals("2026-01-30", ReadingPlanCalculator.computeEndDateIso("2026-01-01", 30))
    }

    @Test
    fun todayAssignmentsAndNextUnreadRespectProgress() {
        val ordered = ReadingPlanCalculator.buildReadingOrder(listOf(8)) // Ruth: 4 chapters
        assertEquals(4, ordered.size)

        val c1 = ReadingChapterCoord(8, 1)
        val c2 = ReadingChapterCoord(8, 2)
        val c3 = ReadingChapterCoord(8, 3)
        val c4 = ReadingChapterCoord(8, 4)

        val today = ReadingPlanCalculator.computeTodayAssignments(
            ordered = ordered,
            completedSet = setOf(c1),
            completedTodaySet = setOf(c1),
            dailyChapters = 2,
        )
        assertEquals(listOf(c1, c2), today)
        assertEquals(c3, ReadingPlanCalculator.findNextUnread(ordered, setOf(c1), after = c2))
        assertNull(ReadingPlanCalculator.findNextUnread(ordered, setOf(c1, c2, c3, c4)))
    }
}
