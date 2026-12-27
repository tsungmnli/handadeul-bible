package com.tsungmn.handadeulbible.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class ReadingPlanSummary(
    val id: String,
    val title: String,
    val dailyChapters: Int,
    val completedChapters: Int,
    val targetChapters: Int,
    val startDate: String,
    val endDate: String,
) {
    val progressFraction: Float
        get() = if (targetChapters <= 0) 0f else (completedChapters.toFloat() / targetChapters.toFloat()).coerceIn(0f, 1f)
}

@Immutable
data class RecentSermonSummary(
    val id: String,
    val title: String,
    val speaker: String?,
    val worshipType: String,
    val recordedAtEpochMs: Long,
)

@Immutable
data class HomeShortcutCounts(
    val bookmarkCount: Int = 0,
    val memoCount: Int = 0,
)

@Immutable
data class HomeDashboardData(
    val dailyVerse: DailyVerse,
    val readingPlan: ReadingPlanSummary? = null,
    val recentSermon: RecentSermonSummary? = null,
    val shortcutCounts: HomeShortcutCounts = HomeShortcutCounts(),
)
