package com.tsungmn.handadeulbible.ui.screens.readingplan

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BookReadingProgressItem
import com.tsungmn.handadeulbible.domain.model.ReadingChapterCoord
import com.tsungmn.handadeulbible.domain.model.ReadingPlanRecord
import com.tsungmn.handadeulbible.domain.model.TodayReadingChapterItem

@Immutable
data class ReadingPlanActiveViewData(
    val plan: ReadingPlanRecord,
    val totalChapters: Int,
    val completedCount: Int,
    val progressFraction: Float,
    val todayItems: List<TodayReadingChapterItem>,
    val todayCompletedCount: Int,
    val bookProgress: List<BookReadingProgressItem>,
    val nextUnread: ReadingChapterCoord?,
)

@Immutable
data class ReadingPlanContent(
    val activePlan: ReadingPlanActiveViewData? = null,
    val allPlans: List<ReadingPlanRecord> = emptyList(),
    val availableBooks: List<BibleBookInfo> = emptyList(),
    val snackbarMessage: String? = null,
)

@Immutable
sealed interface ReadingPlanUiState {
    data object Loading : ReadingPlanUiState
    data class Error(val message: String) : ReadingPlanUiState
    data class Success(val content: ReadingPlanContent) : ReadingPlanUiState
}
