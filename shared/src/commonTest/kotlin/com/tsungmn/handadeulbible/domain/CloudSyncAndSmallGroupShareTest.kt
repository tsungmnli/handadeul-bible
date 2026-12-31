package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.backup.BackupBookmarkItem
import com.tsungmn.handadeulbible.domain.backup.BackupHighlightItem
import com.tsungmn.handadeulbible.domain.backup.BackupMemoItem
import com.tsungmn.handadeulbible.domain.backup.BackupPreferenceItem
import com.tsungmn.handadeulbible.domain.backup.BackupReadingPlanItem
import com.tsungmn.handadeulbible.domain.backup.BackupReadingProgressItem
import com.tsungmn.handadeulbible.domain.backup.BackupSermonItem
import com.tsungmn.handadeulbible.domain.backup.BackupSermonPassageItem
import com.tsungmn.handadeulbible.domain.backup.BackupSermonTimestampItem
import com.tsungmn.handadeulbible.domain.backup.HandadeulBackupSnapshot
import com.tsungmn.handadeulbible.domain.model.SermonDetailData
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.model.SermonRecordingItem
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.sync.HandadeulSnapshotMerger
import com.tsungmn.handadeulbible.domain.sync.SmallGroupShareFormatter
import com.tsungmn.handadeulbible.domain.sync.SmallGroupShareOptions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudSyncAndSmallGroupShareTest {

    @Test
    fun mergesSnapshotsWithLwwAndUnionWithoutLosingReadingProgress() {
        val local = HandadeulBackupSnapshot(
            exportedAtEpochMs = 100L,
            preferences = listOf(BackupPreferenceItem("theme_mode", "LIGHT", 100L)),
            bookmarks = listOf(BackupBookmarkItem(1, 1, 1, 100L)),
            highlights = listOf(BackupHighlightItem(1, 1, 1, "yellow", 100L)),
            memos = listOf(BackupMemoItem("m1", 1, 1, 1, 1, "로컬 메모", null, 100L, 200L)),
            readingPlans = listOf(
                BackupReadingPlanItem(
                    id = "plan1",
                    title = "1년 1독",
                    bookIds = listOf(1, 2),
                    startDate = "2026-01-01",
                    endDate = "2026-12-31",
                    dailyChapters = 3,
                    alarmEnabled = false,
                    isActive = true,
                    createdAt = 100L,
                    completedChapters = listOf(
                        BackupReadingProgressItem(1, 1, 100L),
                        BackupReadingProgressItem(1, 2, 110L),
                    ),
                ),
            ),
            sermons = listOf(
                BackupSermonItem(
                    id = "s1",
                    title = "로컬 제목",
                    recordedAt = 100L,
                    updatedAt = 150L,
                    passages = listOf(BackupSermonPassageItem("p1", "s1", 1, 1, null, 1, 3)),
                    timestamps = listOf(BackupSermonTimestampItem("t1", "s1", 10_000L, "00:10", "서론", true, 100L)),
                ),
            ),
        )
        val remote = HandadeulBackupSnapshot(
            exportedAtEpochMs = 200L,
            preferences = listOf(BackupPreferenceItem("theme_mode", "DARK", 250L)),
            bookmarks = listOf(BackupBookmarkItem(19, 23, 1, 200L)),
            highlights = listOf(BackupHighlightItem(1, 1, 1, "blue", 220L)),
            memos = listOf(BackupMemoItem("m1", 1, 1, 1, 1, "이전 원격 메모", null, 100L, 120L)),
            readingPlans = listOf(
                BackupReadingPlanItem(
                    id = "plan1",
                    title = "1년 1독",
                    bookIds = listOf(1, 2),
                    startDate = "2026-01-01",
                    endDate = "2026-12-31",
                    dailyChapters = 3,
                    alarmEnabled = false,
                    isActive = true,
                    createdAt = 100L,
                    completedChapters = listOf(
                        BackupReadingProgressItem(1, 2, 90L),
                        BackupReadingProgressItem(1, 3, 210L),
                    ),
                ),
            ),
            sermons = listOf(
                BackupSermonItem(
                    id = "s1",
                    title = "원격 최신 제목",
                    recordedAt = 100L,
                    updatedAt = 300L,
                    passages = listOf(BackupSermonPassageItem("p2", "s1", 19, 23, null, 1, 6)),
                    timestamps = listOf(BackupSermonTimestampItem("t2", "s1", 30_000L, "00:30", "결론", true, 200L)),
                ),
            ),
        )

        val result = HandadeulSnapshotMerger.merge(local, remote, mergedAtEpochMs = 500L)
        val merged = result.mergedSnapshot

        assertEquals("DARK", merged.preferences.single().value)
        assertEquals(2, merged.bookmarks.size)
        assertEquals("blue", merged.highlights.single().colorKey)
        assertEquals("로컬 메모", merged.memos.single().content)
        assertEquals(3, merged.readingPlans.single().completedChapters.size)
        assertEquals("원격 최신 제목", merged.sermons.single().title)
        assertEquals(2, merged.sermons.single().passages.size)
        assertEquals(2, merged.sermons.single().timestamps.size)
        assertEquals(4, result.stats.conflictsResolved)
    }

    @Test
    fun formatsSmallGroupShareTextAccordingToSelectedOptions() {
        val detail = SermonDetailData(
            sermon = SermonRecordingItem(
                id = "sermon_1",
                title = "은혜로 살아가는 한 주",
                speaker = "김목사",
                worshipType = WorshipType.SUNDAY,
                audioPath = "",
                durationMs = 120_000L,
                recordedAt = 100L,
                applicationNote = "매일 아침 말씀 한 장 읽기",
                prayerRequest = "구역 식구들의 평안을 위해",
            ),
            passages = listOf(SermonPassageRef("p1", "sermon_1", 19, 23, 1, 6, displayLabel = "시편 23:1~6")),
            timestamps = listOf(SermonTimestampItem("t1", "sermon_1", 45_000L, "00:45", "핵심 적용")),
        )

        val defaultText = SmallGroupShareFormatter.format(detail, "주일예배")
        assertTrue(defaultText.contains("[주일예배] 은혜로 살아가는 한 주"))
        assertTrue(defaultText.contains("시편 23:1~6"))
        assertTrue(defaultText.contains("매일 아침 말씀 한 장 읽기"))
        assertTrue(defaultText.contains("구역 식구들의 평안을 위해"))
        assertFalse(defaultText.contains("00:45"))

        val withTimestamps = SmallGroupShareFormatter.format(
            detail = detail,
            worshipTypeLabel = "주일예배",
            options = SmallGroupShareOptions(includePrayer = false, includeTimestamps = true),
        )
        assertFalse(withTimestamps.contains("기도제목"))
        assertTrue(withTimestamps.contains("[00:45] 핵심 적용"))
    }
}
