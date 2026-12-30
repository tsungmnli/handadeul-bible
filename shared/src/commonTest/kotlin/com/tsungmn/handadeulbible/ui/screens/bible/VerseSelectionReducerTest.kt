package com.tsungmn.handadeulbible.ui.screens.bible

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VerseSelectionReducerTest {

    @Test
    fun tappingVerseInGroupInitiallySelectsWholeGroup() {
        val groups = listOf(1..3, 5..6)
        val result = VerseSelectionReducer.toggle(
            current = VerseSelectionSnapshot(),
            tappedVerse = 2,
            memoGroups = groups,
        )
        assertEquals(setOf(1, 2, 3), result.selectedVerses)
        assertEquals(VerseSelectionModeState.GroupLocked, result.mode)
        assertEquals(1..3, result.lockedGroupRange)
    }

    @Test
    fun cancellingOneVerseInLockedGroupClearsAllAndSwitchesToIndividualMode() {
        val groups = listOf(1..3, 5..6)
        val locked = VerseSelectionReducer.toggle(VerseSelectionSnapshot(), 1, groups)
        val cancelled = VerseSelectionReducer.toggle(locked, 2, groups)

        assertTrue(cancelled.selectedVerses.isEmpty())
        assertEquals(VerseSelectionModeState.IndividualMode, cancelled.mode)
        assertNull(cancelled.lockedGroupRange)

        // 이후 다른 그룹의 구절을 탭해도 단일 선택으로 동작
        val singleAfterCancel = VerseSelectionReducer.toggle(cancelled, 5, groups)
        assertEquals(setOf(5), singleAfterCancel.selectedVerses)
        assertEquals(VerseSelectionModeState.IndividualMode, singleAfterCancel.mode)
    }

    @Test
    fun tappingOutsideGroupUsesIndividualSelectionAndResetRestoresIdle() {
        val groups = listOf(1..3)
        val single = VerseSelectionReducer.toggle(VerseSelectionSnapshot(), 4, groups)
        assertEquals(setOf(4), single.selectedVerses)
        assertEquals(VerseSelectionModeState.IndividualMode, single.mode)

        // 다른 그룹을 선택해도 IndividualMode에서는 단일 선택
        val second = VerseSelectionReducer.toggle(single, 2, groups)
        assertEquals(setOf(4, 2), second.selectedVerses)

        // reset 이후에는 다시 그룹 전체 선택 가능
        val reset = VerseSelectionReducer.reset()
        assertEquals(VerseSelectionModeState.Idle, reset.mode)
        val groupAgain = VerseSelectionReducer.toggle(reset, 3, groups)
        assertEquals(setOf(1, 2, 3), groupAgain.selectedVerses)
        assertEquals(VerseSelectionModeState.GroupLocked, groupAgain.mode)
    }
}
