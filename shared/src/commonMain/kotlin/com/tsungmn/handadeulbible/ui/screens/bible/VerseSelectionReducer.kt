package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.runtime.Immutable

/**
 * 구절 그룹 선택 상태 머신
 * - Idle: 최초 탭 시 다중 구절 메모 그룹에 속하면 그룹 전체를 선택(GroupLocked), 아니면 단일 선택(IndividualMode)
 * - GroupLocked: 그룹 내 구절 하나를 탭해 취소하면 그룹 전체 취소 후 IndividualMode로 전환
 * - IndividualMode: 이후 어떤 구절(다른 그룹 포함)을 탭해도 단일 선택/해제로 동작
 */
enum class VerseSelectionModeState {
    Idle,
    GroupLocked,
    IndividualMode,
}

@Immutable
data class VerseSelectionSnapshot(
    val selectedVerses: Set<Int> = emptySet(),
    val mode: VerseSelectionModeState = VerseSelectionModeState.Idle,
    val lockedGroupRange: IntRange? = null,
)

object VerseSelectionReducer {
    fun toggle(
        current: VerseSelectionSnapshot,
        tappedVerse: Int,
        memoGroups: List<IntRange>,
    ): VerseSelectionSnapshot = when (current.mode) {
        VerseSelectionModeState.Idle -> {
            val matchingGroup = memoGroups.firstOrNull { group ->
                group.first < group.last && tappedVerse in group
            }
            if (matchingGroup != null) {
                VerseSelectionSnapshot(
                    selectedVerses = matchingGroup.toSet(),
                    mode = VerseSelectionModeState.GroupLocked,
                    lockedGroupRange = matchingGroup,
                )
            } else {
                VerseSelectionSnapshot(
                    selectedVerses = setOf(tappedVerse),
                    mode = VerseSelectionModeState.IndividualMode,
                    lockedGroupRange = null,
                )
            }
        }

        VerseSelectionModeState.GroupLocked -> {
            if (tappedVerse in current.selectedVerses) {
                // 그룹 내 하나라도 취소시키면 그룹 전체를 해제하고 개별 선택 모드로 전환
                VerseSelectionSnapshot(
                    selectedVerses = emptySet(),
                    mode = VerseSelectionModeState.IndividualMode,
                    lockedGroupRange = null,
                )
            } else {
                VerseSelectionSnapshot(
                    selectedVerses = current.selectedVerses + tappedVerse,
                    mode = VerseSelectionModeState.IndividualMode,
                    lockedGroupRange = null,
                )
            }
        }

        VerseSelectionModeState.IndividualMode -> {
            val updated = current.selectedVerses.toMutableSet()
            if (!updated.add(tappedVerse)) updated.remove(tappedVerse)
            VerseSelectionSnapshot(
                selectedVerses = updated,
                mode = VerseSelectionModeState.IndividualMode,
                lockedGroupRange = null,
            )
        }
    }

    fun reset(): VerseSelectionSnapshot = VerseSelectionSnapshot()
}
