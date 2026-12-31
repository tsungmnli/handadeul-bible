package com.tsungmn.handadeulbible.domain.sync

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.domain.backup.BackupBibleWindowItem
import com.tsungmn.handadeulbible.domain.backup.BackupBookmarkItem
import com.tsungmn.handadeulbible.domain.backup.BackupHighlightItem
import com.tsungmn.handadeulbible.domain.backup.BackupHymnUserItem
import com.tsungmn.handadeulbible.domain.backup.BackupMemoItem
import com.tsungmn.handadeulbible.domain.backup.BackupPreferenceItem
import com.tsungmn.handadeulbible.domain.backup.BackupReadingPlanItem
import com.tsungmn.handadeulbible.domain.backup.BackupReadingProgressItem
import com.tsungmn.handadeulbible.domain.backup.BackupSermonItem
import com.tsungmn.handadeulbible.domain.backup.BackupVocabularyItem
import com.tsungmn.handadeulbible.domain.backup.HandadeulBackupSnapshot

enum class CloudSyncProvider(val label: String) {
    GOOGLE("Google"),
    APPLE("Apple"),
}

@Immutable
data class CloudSyncAccount(
    val provider: CloudSyncProvider,
    val email: String,
    val displayName: String,
    val signedInAtEpochMs: Long,
)

@Immutable
data class CloudSyncUiState(
    val account: CloudSyncAccount? = null,
    val autoSyncEnabled: Boolean = false,
    val lastSyncedAtEpochMs: Long? = null,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
)

@Immutable
data class SyncMergeStats(
    val bookmarksMerged: Int,
    val highlightsMerged: Int,
    val memosMerged: Int,
    val readingChaptersMerged: Int,
    val sermonsMerged: Int,
    val hymnItemsMerged: Int,
    val conflictsResolved: Int,
)

@Immutable
data class SyncMergeResult(
    val mergedSnapshot: HandadeulBackupSnapshot,
    val stats: SyncMergeStats,
)

/**
 * 오프라인 우선 사용자 DB 스냅샷 무손실 병합 엔진 (Phase 6.3)
 * - 북마크·통독 완료 장·설교 본문/타임스탬프: 합집합(Union) 병합으로 기록 유실 방지
 * - 환경설정·하이라이트·메모·찬양 항목·성경 창: 최신 수정 시각(LWW) 기준 충돌 해결
 */
object HandadeulSnapshotMerger {

    fun merge(
        local: HandadeulBackupSnapshot,
        remote: HandadeulBackupSnapshot,
        mergedAtEpochMs: Long,
    ): SyncMergeResult {
        var conflicts = 0

        // 1. preferences (LWW by updatedAt per key)
        val prefMap = LinkedHashMap<String, BackupPreferenceItem>()
        local.preferences.forEach { prefMap[it.key] = it }
        remote.preferences.forEach { rem ->
            val cur = prefMap[rem.key]
            if (cur == null) {
                prefMap[rem.key] = rem
            } else {
                if (cur.value != rem.value) conflicts += 1
                if (rem.updatedAt > cur.updatedAt) prefMap[rem.key] = rem
            }
        }

        // 2. bookmarks (union by bookId/chapter/verse, max createdAt)
        val bookmarkMap = LinkedHashMap<Triple<Int, Int, Int>, BackupBookmarkItem>()
        local.bookmarks.forEach { bookmarkMap[Triple(it.bookId, it.chapter, it.verse)] = it }
        remote.bookmarks.forEach { rem ->
            val key = Triple(rem.bookId, rem.chapter, rem.verse)
            val cur = bookmarkMap[key]
            if (cur == null || rem.createdAt > cur.createdAt) {
                bookmarkMap[key] = rem
            }
        }

        // 3. highlights (LWW by createdAt per bookId/chapter/verse)
        val highlightMap = LinkedHashMap<Triple<Int, Int, Int>, BackupHighlightItem>()
        local.highlights.forEach { highlightMap[Triple(it.bookId, it.chapter, it.verse)] = it }
        remote.highlights.forEach { rem ->
            val key = Triple(rem.bookId, rem.chapter, rem.verse)
            val cur = highlightMap[key]
            if (cur == null) {
                highlightMap[key] = rem
            } else {
                if (cur.colorKey != rem.colorKey) conflicts += 1
                if (rem.createdAt > cur.createdAt) highlightMap[key] = rem
            }
        }

        // 4. memos (LWW by updatedAt per id)
        val memoMap = LinkedHashMap<String, BackupMemoItem>()
        local.memos.forEach { memoMap[it.id] = it }
        remote.memos.forEach { rem ->
            val cur = memoMap[rem.id]
            if (cur == null) {
                memoMap[rem.id] = rem
            } else {
                if (cur.content != rem.content || cur.drawingStrokesJson != rem.drawingStrokesJson) {
                    conflicts += 1
                }
                if (rem.updatedAt > cur.updatedAt) memoMap[rem.id] = rem
            }
        }

        // 5. bibleWindows (LWW by updatedAt per id, single active window guaranteed)
        val windowMap = LinkedHashMap<String, BackupBibleWindowItem>()
        local.bibleWindows.forEach { windowMap[it.id] = it }
        remote.bibleWindows.forEach { rem ->
            val cur = windowMap[rem.id]
            if (cur == null || rem.updatedAt > cur.updatedAt) {
                windowMap[rem.id] = rem
            }
        }
        val mergedWindowsRaw = windowMap.values.sortedBy { it.sortOrder }
        val activeWindowId = mergedWindowsRaw.firstOrNull { it.isActive }?.id
            ?: mergedWindowsRaw.firstOrNull()?.id
        val mergedWindows = mergedWindowsRaw.map { it.copy(isActive = it.id == activeWindowId) }

        // 6. readingPlans (union completedChapters so read progress is never lost)
        val planMap = LinkedHashMap<String, BackupReadingPlanItem>()
        local.readingPlans.forEach { planMap[it.id] = it }
        remote.readingPlans.forEach { rem ->
            val cur = planMap[rem.id]
            if (cur == null) {
                planMap[rem.id] = rem
            } else {
                val base = if (rem.createdAt > cur.createdAt) rem else cur
                val progressMap = LinkedHashMap<Pair<Int, Int>, BackupReadingProgressItem>()
                cur.completedChapters.forEach { progressMap[it.bookId to it.chapter] = it }
                rem.completedChapters.forEach { ch ->
                    val k = ch.bookId to ch.chapter
                    val prev = progressMap[k]
                    if (prev == null || ch.completedAt > prev.completedAt) {
                        progressMap[k] = ch
                    }
                }
                planMap[rem.id] = base.copy(completedChapters = progressMap.values.toList())
            }
        }

        // 7. sermons (LWW metadata + union passages & timestamps by id)
        val sermonMap = LinkedHashMap<String, BackupSermonItem>()
        local.sermons.forEach { sermonMap[it.id] = it }
        remote.sermons.forEach { rem ->
            val cur = sermonMap[rem.id]
            if (cur == null) {
                sermonMap[rem.id] = rem
            } else {
                val base = if (rem.updatedAt > cur.updatedAt) rem else cur
                val passages = (cur.passages + rem.passages).distinctBy { it.id }
                val timestamps = (cur.timestamps + rem.timestamps)
                    .distinctBy { it.id }
                    .sortedBy { it.offsetMs }
                if (cur.title != rem.title || cur.applicationNote != rem.applicationNote) {
                    conflicts += 1
                }
                sermonMap[rem.id] = base.copy(
                    passages = passages,
                    timestamps = timestamps,
                )
            }
        }

        // 8. vocabularyItems (keep higher masteryLevel, tie-break by createdAt)
        val vocabMap = LinkedHashMap<String, BackupVocabularyItem>()
        local.vocabularyItems.forEach { vocabMap[it.id] = it }
        remote.vocabularyItems.forEach { rem ->
            val cur = vocabMap[rem.id]
            if (cur == null) {
                vocabMap[rem.id] = rem
            } else if (
                rem.masteryLevel > cur.masteryLevel ||
                (rem.masteryLevel == cur.masteryLevel && rem.createdAt > cur.createdAt)
            ) {
                vocabMap[rem.id] = rem
            }
        }

        // 9. hymnUserItems (LWW by updatedAt per id)
        val hymnMap = LinkedHashMap<String, BackupHymnUserItem>()
        local.hymnUserItems.forEach { hymnMap[it.id] = it }
        remote.hymnUserItems.forEach { rem ->
            val cur = hymnMap[rem.id]
            if (cur == null) {
                hymnMap[rem.id] = rem
            } else {
                if (cur.personalNote != rem.personalNote || cur.externalTitle != rem.externalTitle) {
                    conflicts += 1
                }
                if (rem.updatedAt > cur.updatedAt) hymnMap[rem.id] = rem
            }
        }

        val mergedPlans = planMap.values.toList()
        val totalChapters = mergedPlans.sumOf { it.completedChapters.size }
        val mergedSnapshot = HandadeulBackupSnapshot(
            formatVersion = maxOf(local.formatVersion, remote.formatVersion),
            exportedAtEpochMs = mergedAtEpochMs,
            preferences = prefMap.values.toList(),
            bookmarks = bookmarkMap.values.toList(),
            highlights = highlightMap.values.toList(),
            memos = memoMap.values.toList(),
            bibleWindows = mergedWindows,
            readingPlans = mergedPlans,
            sermons = sermonMap.values.toList(),
            vocabularyItems = vocabMap.values.toList(),
            hymnUserItems = hymnMap.values.toList(),
        )
        return SyncMergeResult(
            mergedSnapshot = mergedSnapshot,
            stats = SyncMergeStats(
                bookmarksMerged = mergedSnapshot.bookmarks.size,
                highlightsMerged = mergedSnapshot.highlights.size,
                memosMerged = mergedSnapshot.memos.size,
                readingChaptersMerged = totalChapters,
                sermonsMerged = mergedSnapshot.sermons.size,
                hymnItemsMerged = mergedSnapshot.hymnUserItems.size,
                conflictsResolved = conflicts,
            ),
        )
    }
}
