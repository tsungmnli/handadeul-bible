package com.tsungmn.handadeulbible.data.repository

import com.tsungmn.handadeulbible.db.user.UserDatabase
import com.tsungmn.handadeulbible.domain.model.BibleWindowTab
import com.tsungmn.handadeulbible.domain.model.HomeShortcutCounts
import com.tsungmn.handadeulbible.domain.model.ReadingPlanSummary
import com.tsungmn.handadeulbible.domain.model.RecentSermonSummary
import com.tsungmn.handadeulbible.domain.model.VerseMemoItem
import com.tsungmn.handadeulbible.domain.repository.UserRepository

class SqlDelightUserRepository(
    private val database: UserDatabase,
) : UserRepository {

    private val q get() = database.userSchemaQueries

    override suspend fun getActiveReadingPlanSummary(): ReadingPlanSummary? {
        val plan = q.selectActiveReadingPlan().executeAsOneOrNull() ?: return null
        val completed = q.countCompletedChaptersForPlan(plan.id).executeAsOne().toInt()
        val estimatedTotal = when (plan.preset_key) {
            "year_1" -> 1189
            "nt_90" -> 260
            "ps_prov_30" -> 181
            else -> (plan.daily_chapters.toInt() * 30).coerceAtLeast(completed.coerceAtLeast(1))
        }
        return ReadingPlanSummary(
            id = plan.id,
            title = plan.title,
            dailyChapters = plan.daily_chapters.toInt(),
            completedChapters = completed,
            targetChapters = estimatedTotal,
            startDate = plan.start_date,
            endDate = plan.end_date,
        )
    }

    override suspend fun getLatestSermonSummary(): RecentSermonSummary? {
        val sermon = q.selectLatestSermon().executeAsOneOrNull() ?: return null
        return RecentSermonSummary(
            id = sermon.id,
            title = sermon.title?.takeIf { it.isNotBlank() } ?: "제목 없는 설교",
            speaker = sermon.speaker?.takeIf { it.isNotBlank() },
            worshipType = sermon.worship_type,
            recordedAtEpochMs = sermon.recorded_at,
        )
    }

    override suspend fun getHomeShortcutCounts(): HomeShortcutCounts = HomeShortcutCounts(
        bookmarkCount = q.countBookmarks().executeAsOne().toInt(),
        memoCount = q.countMemos().executeAsOne().toInt(),
    )

    override suspend fun getPreference(key: String): String? =
        q.selectPreference(key).executeAsOneOrNull()

    override suspend fun setPreference(key: String, value: String, updatedAtEpochMs: Long) {
        q.upsertPreference(key, value, updatedAtEpochMs)
    }

    override suspend fun toggleBookmark(
        bookId: Int,
        chapter: Int,
        verse: Int,
        enabled: Boolean,
        timestampMs: Long,
    ) {
        if (enabled) {
            q.upsertBookmark(bookId.toLong(), chapter.toLong(), verse.toLong(), timestampMs)
        } else {
            q.deleteBookmark(bookId.toLong(), chapter.toLong(), verse.toLong())
        }
    }

    override suspend fun getBookmarkedVerses(bookId: Int, chapter: Int): Set<Int> =
        q.selectBookmarksForChapter(bookId.toLong(), chapter.toLong())
            .executeAsList()
            .map { it.toInt() }
            .toSet()

    override suspend fun getHighlightedVerses(bookId: Int, chapter: Int): Map<Int, String> =
        q.selectHighlightsForChapter(bookId.toLong(), chapter.toLong())
            .executeAsList()
            .associate { it.verse.toInt() to it.color_key }

    override suspend fun setHighlight(
        bookId: Int,
        chapter: Int,
        verse: Int,
        colorKey: String?,
        timestampMs: Long,
    ) {
        if (colorKey != null) {
            q.upsertHighlight(bookId.toLong(), chapter.toLong(), verse.toLong(), colorKey, timestampMs)
        } else {
            q.deleteHighlight(bookId.toLong(), chapter.toLong(), verse.toLong())
        }
    }

    override suspend fun getChapterMemos(bookId: Int, chapter: Int): List<VerseMemoItem> =
        q.selectMemosForChapter(bookId.toLong(), chapter.toLong()).executeAsList().map { row ->
            VerseMemoItem(
                id = row.id,
                bookId = row.book_id.toInt(),
                chapter = row.chapter.toInt(),
                verseStart = row.verse_start.toInt(),
                verseEnd = row.verse_end.toInt(),
                content = row.content,
                drawingStrokesJson = row.drawing_strokes_json,
                updatedAt = row.updated_at,
            )
        }

    override suspend fun getOverlappingMemos(
        bookId: Int,
        chapter: Int,
        verseStart: Int,
        verseEnd: Int,
    ): List<VerseMemoItem> =
        q.selectOverlappingMemosForRange(
            book_id = bookId.toLong(),
            chapter = chapter.toLong(),
            verse_start = verseEnd.toLong(),
            verse_end = verseStart.toLong(),
        ).executeAsList().map { row ->
            VerseMemoItem(
                id = row.id,
                bookId = row.book_id.toInt(),
                chapter = row.chapter.toInt(),
                verseStart = row.verse_start.toInt(),
                verseEnd = row.verse_end.toInt(),
                content = row.content,
                drawingStrokesJson = row.drawing_strokes_json,
                updatedAt = row.updated_at,
            )
        }

    override suspend fun saveMemo(
        id: String,
        bookId: Int,
        chapter: Int,
        verseStart: Int,
        verseEnd: Int,
        content: String,
        drawingStrokesJson: String?,
        timestampMs: Long,
    ) {
        q.upsertMemo(
            id = id,
            book_id = bookId.toLong(),
            chapter = chapter.toLong(),
            verse_start = verseStart.toLong(),
            verse_end = verseEnd.toLong(),
            content = content,
            drawing_strokes_json = drawingStrokesJson,
            created_at = timestampMs,
            updated_at = timestampMs,
        )
    }

    override suspend fun deleteMemo(id: String) {
        q.deleteMemo(id)
    }

    override suspend fun getRelatedSermonCount(bookId: Int, chapter: Int): Int =
        q.countSermonsForChapter(bookId.toLong(), chapter.toLong()).executeAsOne().toInt()

    override suspend fun getBibleWindows(): List<BibleWindowTab> =
        q.selectAllBibleWindows().executeAsList().map { row ->
            BibleWindowTab(
                id = row.id,
                label = row.label,
                bookId = row.book_id.toInt(),
                chapter = row.chapter.toInt(),
                primaryTranslationId = row.primary_translation_id,
                secondaryTranslationId = row.secondary_translation_id,
                sortOrder = row.sort_order.toInt(),
                isActive = row.is_active != 0L,
                updatedAt = row.updated_at,
            )
        }

    override suspend fun saveBibleWindow(window: BibleWindowTab) {
        q.upsertBibleWindow(
            id = window.id,
            label = window.label,
            book_id = window.bookId.toLong(),
            chapter = window.chapter.toLong(),
            primary_translation_id = window.primaryTranslationId,
            secondary_translation_id = window.secondaryTranslationId,
            sort_order = window.sortOrder.toLong(),
            is_active = if (window.isActive) 1L else 0L,
            updated_at = window.updatedAt,
        )
    }

    override suspend fun deleteBibleWindow(id: String) {
        q.deleteBibleWindow(id)
    }

    override suspend fun setActiveBibleWindow(id: String, updatedAt: Long) {
        database.transaction {
            q.clearActiveBibleWindows()
            q.setActiveBibleWindow(updated_at = updatedAt, id = id)
        }
    }
}
