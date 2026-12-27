package com.tsungmn.handadeulbible.domain.repository

import com.tsungmn.handadeulbible.domain.model.HomeShortcutCounts
import com.tsungmn.handadeulbible.domain.model.ReadingPlanSummary
import com.tsungmn.handadeulbible.domain.model.RecentSermonSummary

interface UserRepository {
    suspend fun getActiveReadingPlanSummary(): ReadingPlanSummary?
    suspend fun getLatestSermonSummary(): RecentSermonSummary?
    suspend fun getHomeShortcutCounts(): HomeShortcutCounts
    suspend fun getPreference(key: String): String?
    suspend fun setPreference(key: String, value: String, updatedAtEpochMs: Long)
    suspend fun toggleBookmark(bookId: Int, chapter: Int, verse: Int, enabled: Boolean, timestampMs: Long)
}
