package com.tsungmn.handadeulbible.domain.repository

import com.tsungmn.handadeulbible.domain.model.BibleWindowTab
import com.tsungmn.handadeulbible.domain.model.HomeShortcutCounts
import com.tsungmn.handadeulbible.domain.model.ReadingPlanSummary
import com.tsungmn.handadeulbible.domain.model.RecentSermonSummary
import com.tsungmn.handadeulbible.domain.model.VerseMemoItem

interface UserRepository {
    suspend fun getActiveReadingPlanSummary(): ReadingPlanSummary?
    suspend fun getLatestSermonSummary(): RecentSermonSummary?
    suspend fun getHomeShortcutCounts(): HomeShortcutCounts
    suspend fun getPreference(key: String): String?
    suspend fun setPreference(key: String, value: String, updatedAtEpochMs: Long)
    suspend fun toggleBookmark(bookId: Int, chapter: Int, verse: Int, enabled: Boolean, timestampMs: Long)
    suspend fun getBookmarkedVerses(bookId: Int, chapter: Int): Set<Int>
    suspend fun getHighlightedVerses(bookId: Int, chapter: Int): Map<Int, String>
    suspend fun setHighlight(bookId: Int, chapter: Int, verse: Int, colorKey: String?, timestampMs: Long)
    suspend fun getChapterMemos(bookId: Int, chapter: Int): List<VerseMemoItem>
    suspend fun getOverlappingMemos(
        bookId: Int,
        chapter: Int,
        verseStart: Int,
        verseEnd: Int,
    ): List<VerseMemoItem>

    suspend fun saveMemo(
        id: String,
        bookId: Int,
        chapter: Int,
        verseStart: Int,
        verseEnd: Int,
        content: String,
        drawingStrokesJson: String? = null,
        timestampMs: Long,
    )

    suspend fun deleteMemo(id: String)
    suspend fun getRelatedSermonCount(bookId: Int, chapter: Int): Int

    suspend fun getBibleWindows(): List<BibleWindowTab>
    suspend fun saveBibleWindow(window: BibleWindowTab)
    suspend fun deleteBibleWindow(id: String)
    suspend fun setActiveBibleWindow(id: String, updatedAt: Long)
}
