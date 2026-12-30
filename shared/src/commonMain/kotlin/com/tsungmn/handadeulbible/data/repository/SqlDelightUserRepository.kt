package com.tsungmn.handadeulbible.data.repository

import com.tsungmn.handadeulbible.db.user.UserDatabase
import com.tsungmn.handadeulbible.domain.model.BibleWindowTab
import com.tsungmn.handadeulbible.domain.model.ChapterSermonLink
import com.tsungmn.handadeulbible.domain.model.HomeShortcutCounts
import com.tsungmn.handadeulbible.domain.model.ReadingChapterProgress
import com.tsungmn.handadeulbible.domain.model.ReadingPlanCalculator
import com.tsungmn.handadeulbible.domain.model.ReadingPlanRecord
import com.tsungmn.handadeulbible.domain.model.ReadingPlanSummary
import com.tsungmn.handadeulbible.domain.model.RecentSermonSummary
import com.tsungmn.handadeulbible.domain.model.SermonDetailData
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.model.SermonRecordingItem
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
import com.tsungmn.handadeulbible.domain.model.VerseMemoItem
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.repository.UserRepository

class SqlDelightUserRepository(
    private val database: UserDatabase,
) : UserRepository {

    private val q get() = database.userSchemaQueries

    override suspend fun getActiveReadingPlanSummary(): ReadingPlanSummary? {
        val plan = q.selectActiveReadingPlan().executeAsOneOrNull() ?: return null
        val completed = q.countCompletedChaptersForPlan(plan.id).executeAsOne().toInt()
        val storedBookIds = q.selectReadingPlanBooks(plan.id).executeAsList().map { it.toInt() }
        val targetChapters = if (storedBookIds.isNotEmpty()) {
            ReadingPlanCalculator.totalChapters(storedBookIds)
        } else {
            when (plan.preset_key) {
                "year_1" -> 1189
                "nt_90" -> 260
                "ps_prov_30" -> 181
                else -> (plan.daily_chapters.toInt() * 30).coerceAtLeast(completed.coerceAtLeast(1))
            }
        }
        return ReadingPlanSummary(
            id = plan.id,
            title = plan.title,
            dailyChapters = plan.daily_chapters.toInt(),
            completedChapters = completed,
            targetChapters = targetChapters,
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

    override suspend fun getAllSermons(): List<SermonRecordingItem> =
        q.selectAllSermons().executeAsList().map { row ->
            val passages = q.selectPassagesForSermon(row.id).executeAsList().map { p ->
                SermonPassageRef(
                    id = p.id,
                    sermonId = p.sermon_id,
                    bookId = p.book_id.toInt(),
                    chapter = p.chapter.toInt(),
                    verseStart = p.verse_start?.toInt(),
                    verseEnd = p.verse_end?.toInt(),
                    chapterEnd = p.chapter_end?.toInt(),
                )
            }
            val tsCount = q.countTimestampsForSermon(row.id).executeAsOne().toInt()
            SermonRecordingItem(
                id = row.id,
                title = row.title?.takeIf { it.isNotBlank() } ?: "제목 없는 설교",
                speaker = row.speaker?.takeIf { it.isNotBlank() },
                worshipType = WorshipType.fromCode(row.worship_type),
                sourceLang = row.source_lang,
                audioPath = row.audio_path,
                durationMs = row.duration_ms,
                recordedAt = row.recorded_at,
                transcriptText = row.transcript_text,
                aiSummaryJson = row.ai_summary_json,
                applicationNote = row.application_note,
                prayerRequest = row.prayer_request,
                updatedAt = row.updated_at,
                passages = passages,
                timestampCount = tsCount,
            )
        }

    override suspend fun getSermonDetail(sermonId: String): SermonDetailData? {
        val row = q.selectSermonById(sermonId).executeAsOneOrNull() ?: return null
        val passages = q.selectPassagesForSermon(sermonId).executeAsList().map { p ->
            SermonPassageRef(
                id = p.id,
                sermonId = p.sermon_id,
                bookId = p.book_id.toInt(),
                chapter = p.chapter.toInt(),
                verseStart = p.verse_start?.toInt(),
                verseEnd = p.verse_end?.toInt(),
                chapterEnd = p.chapter_end?.toInt(),
            )
        }
        val timestamps = q.selectTimestampsForSermon(sermonId).executeAsList().map { ts ->
            SermonTimestampItem(
                id = ts.id,
                sermonId = ts.sermon_id,
                offsetMs = ts.offset_ms,
                label = ts.label,
                note = ts.note,
                isBookmarked = ts.is_bookmarked != 0L,
                createdAt = ts.created_at,
            )
        }
        return SermonDetailData(
            sermon = SermonRecordingItem(
                id = row.id,
                title = row.title?.takeIf { it.isNotBlank() } ?: "제목 없는 설교",
                speaker = row.speaker?.takeIf { it.isNotBlank() },
                worshipType = WorshipType.fromCode(row.worship_type),
                sourceLang = row.source_lang,
                audioPath = row.audio_path,
                durationMs = row.duration_ms,
                recordedAt = row.recorded_at,
                transcriptText = row.transcript_text,
                aiSummaryJson = row.ai_summary_json,
                applicationNote = row.application_note,
                prayerRequest = row.prayer_request,
                updatedAt = row.updated_at,
                passages = passages,
                timestampCount = timestamps.size,
            ),
            passages = passages,
            timestamps = timestamps,
        )
    }

    override suspend fun saveSermon(sermon: SermonRecordingItem) {
        q.upsertSermon(
            id = sermon.id,
            title = sermon.title.trim().takeIf { it.isNotEmpty() },
            speaker = sermon.speaker?.trim()?.takeIf { it.isNotEmpty() },
            worship_type = sermon.worshipType.code,
            source_lang = sermon.sourceLang,
            audio_path = sermon.audioPath,
            duration_ms = sermon.durationMs,
            recorded_at = sermon.recordedAt,
            transcript_text = sermon.transcriptText,
            ai_summary_json = sermon.aiSummaryJson,
            application_note = sermon.applicationNote,
            prayer_request = sermon.prayerRequest,
            updated_at = sermon.updatedAt,
        )
    }

    override suspend fun deleteSermon(sermonId: String) {
        q.deleteSermonById(sermonId)
    }

    override suspend fun getRecentSpeakers(): List<String> =
        q.selectDistinctSpeakers().executeAsList().filterNotNull()

    override suspend fun addSermonPassage(passage: SermonPassageRef) {
        q.upsertSermonPassage(
            id = passage.id,
            sermon_id = passage.sermonId,
            book_id = passage.bookId.toLong(),
            chapter = passage.chapter.toLong(),
            chapter_end = passage.chapterEnd?.takeIf { it != passage.chapter }?.toLong(),
            verse_start = passage.verseStart?.toLong(),
            verse_end = passage.verseEnd?.toLong(),
        )
    }

    override suspend fun deleteSermonPassage(passageId: String) {
        q.deleteSermonPassage(passageId)
    }

    override suspend fun saveSermonTimestamp(timestamp: SermonTimestampItem) {
        q.upsertSermonTimestamp(
            id = timestamp.id,
            sermon_id = timestamp.sermonId,
            offset_ms = timestamp.offsetMs,
            label = timestamp.label,
            note = timestamp.note,
            is_bookmarked = if (timestamp.isBookmarked) 1L else 0L,
            created_at = timestamp.createdAt,
        )
    }

    override suspend fun deleteSermonTimestamp(timestampId: String) {
        q.deleteSermonTimestamp(timestampId)
    }

    override suspend fun getSermonsForChapter(bookId: Int, chapter: Int): List<ChapterSermonLink> =
        q.selectSermonsForChapter(bookId.toLong(), chapter.toLong()).executeAsList().map { row ->
            ChapterSermonLink(
                id = row.id,
                title = row.title?.takeIf { it.isNotBlank() } ?: "제목 없는 설교",
                speaker = row.speaker?.takeIf { it.isNotBlank() },
                worshipType = WorshipType.fromCode(row.worship_type),
                recordedAt = row.recorded_at,
                durationMs = row.duration_ms,
                chapterStart = row.passage_chapter.toInt(),
                chapterEnd = row.passage_chapter_end?.toInt(),
                verseStart = row.passage_verse_start?.toInt(),
                verseEnd = row.passage_verse_end?.toInt(),
            )
        }

    override suspend fun getAllReadingPlans(): List<ReadingPlanRecord> =
        q.selectAllReadingPlans().executeAsList().map { row ->
            val storedBookIds = q.selectReadingPlanBooks(row.id).executeAsList().map { it.toInt() }
            val resolvedBookIds = storedBookIds.ifEmpty {
                ReadingPlanCalculator.defaultBookIdsForPreset(row.preset_key)
            }
            val completed = q.selectCompletedChaptersForPlan(row.id).executeAsList().map { c ->
                ReadingChapterProgress(
                    bookId = c.book_id.toInt(),
                    chapter = c.chapter.toInt(),
                    completedAtEpochMs = c.completed_at,
                )
            }
            ReadingPlanRecord(
                id = row.id,
                title = row.title,
                presetKey = row.preset_key,
                bookIds = resolvedBookIds,
                startDate = row.start_date,
                endDate = row.end_date,
                dailyChapters = row.daily_chapters.toInt(),
                alarmEnabled = row.alarm_enabled != 0L,
                alarmTime = row.alarm_time,
                isActive = row.is_active != 0L,
                createdAt = row.created_at,
                completed = completed,
            )
        }

    override suspend fun getActiveReadingPlan(): ReadingPlanRecord? =
        getAllReadingPlans().firstOrNull { it.isActive }

    override suspend fun createReadingPlan(plan: ReadingPlanRecord) {
        database.transaction {
            if (plan.isActive) {
                q.deactivateAllReadingPlans()
            }
            q.upsertReadingPlan(
                id = plan.id,
                title = plan.title,
                preset_key = plan.presetKey,
                start_date = plan.startDate,
                end_date = plan.endDate,
                daily_chapters = plan.dailyChapters.toLong(),
                alarm_enabled = if (plan.alarmEnabled) 1L else 0L,
                alarm_time = plan.alarmTime,
                is_active = if (plan.isActive) 1L else 0L,
                created_at = plan.createdAt,
            )
            q.deleteReadingPlanBooks(plan.id)
            plan.bookIds.distinct().forEachIndexed { index, bookId ->
                q.upsertReadingPlanBook(
                    plan_id = plan.id,
                    book_id = bookId.toLong(),
                    sort_order = index.toLong(),
                )
            }
        }
    }

    override suspend fun setActiveReadingPlan(planId: String) {
        database.transaction {
            q.deactivateAllReadingPlans()
            q.setActiveReadingPlan(planId)
        }
    }

    override suspend fun deleteReadingPlan(planId: String) {
        q.deleteReadingPlanById(planId)
    }

    override suspend fun setReadingChapterCompleted(
        planId: String,
        bookId: Int,
        chapter: Int,
        completed: Boolean,
        timestampMs: Long,
    ) {
        if (completed) {
            q.upsertReadingProgress(planId, bookId.toLong(), chapter.toLong(), timestampMs)
        } else {
            q.deleteReadingProgress(planId, bookId.toLong(), chapter.toLong())
        }
    }

    override suspend fun updateReadingPlanAlarm(planId: String, enabled: Boolean, alarmTime: String?) {
        q.updateReadingPlanAlarm(
            alarm_enabled = if (enabled) 1L else 0L,
            alarm_time = alarmTime,
            id = planId,
        )
    }
}
