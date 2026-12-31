package com.tsungmn.handadeulbible.domain.repository

import com.tsungmn.handadeulbible.domain.backup.HandadeulBackupSnapshot
import com.tsungmn.handadeulbible.domain.model.BibleWindowTab
import com.tsungmn.handadeulbible.domain.model.ChapterSermonLink
import com.tsungmn.handadeulbible.domain.model.HomeShortcutCounts
import com.tsungmn.handadeulbible.domain.model.HymnUserRecord
import com.tsungmn.handadeulbible.domain.model.ReadingPlanRecord
import com.tsungmn.handadeulbible.domain.model.ReadingPlanSummary
import com.tsungmn.handadeulbible.domain.model.RecentSermonSummary
import com.tsungmn.handadeulbible.domain.model.SermonDetailData
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.model.SermonRecordingItem
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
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

    // Sermon Recordings (Phase 4)
    suspend fun getAllSermons(): List<SermonRecordingItem>
    suspend fun getSermonDetail(sermonId: String): SermonDetailData?
    suspend fun saveSermon(sermon: SermonRecordingItem)
    suspend fun deleteSermon(sermonId: String)
    suspend fun getRecentSpeakers(): List<String>
    suspend fun addSermonPassage(passage: SermonPassageRef)
    suspend fun deleteSermonPassage(passageId: String)
    suspend fun saveSermonTimestamp(timestamp: SermonTimestampItem)
    suspend fun deleteSermonTimestamp(timestampId: String)
    suspend fun getSermonsForChapter(bookId: Int, chapter: Int): List<ChapterSermonLink>

    // Reading Plans (Phase 3.1 & 3.2)
    suspend fun getAllReadingPlans(): List<ReadingPlanRecord>
    suspend fun getActiveReadingPlan(): ReadingPlanRecord?
    suspend fun createReadingPlan(plan: ReadingPlanRecord)
    suspend fun setActiveReadingPlan(planId: String)
    suspend fun deleteReadingPlan(planId: String)
    suspend fun setReadingChapterCompleted(
        planId: String,
        bookId: Int,
        chapter: Int,
        completed: Boolean,
        timestampMs: Long,
    )
    suspend fun updateReadingPlanAlarm(planId: String, enabled: Boolean, alarmTime: String?)

    // Local JSON Backup & Atomic Restore (Phase 3.4)
    suspend fun exportUserBackupSnapshot(exportedAtEpochMs: Long): HandadeulBackupSnapshot
    suspend fun restoreUserBackupSnapshot(snapshot: HandadeulBackupSnapshot)

    // Hymn User Items (Phase 6.2)
    suspend fun getHymnUserItems(): List<HymnUserRecord>
    suspend fun upsertHymnUserItem(item: HymnUserRecord)
    suspend fun deleteHymnUserItem(id: String)
    suspend fun deleteHymnUserItemByTypeAndHymnId(itemType: String, hymnId: String)
}
