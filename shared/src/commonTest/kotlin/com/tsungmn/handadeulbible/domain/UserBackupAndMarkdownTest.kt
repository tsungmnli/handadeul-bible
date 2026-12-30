package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.backup.BackupBookmarkItem
import com.tsungmn.handadeulbible.domain.backup.BackupMemoItem
import com.tsungmn.handadeulbible.domain.backup.BackupReadingPlanItem
import com.tsungmn.handadeulbible.domain.backup.BackupReadingProgressItem
import com.tsungmn.handadeulbible.domain.backup.BackupSermonItem
import com.tsungmn.handadeulbible.domain.backup.BackupSermonPassageItem
import com.tsungmn.handadeulbible.domain.backup.BackupSermonTimestampItem
import com.tsungmn.handadeulbible.domain.backup.HandadeulBackupCodec
import com.tsungmn.handadeulbible.domain.backup.HandadeulBackupSnapshot
import com.tsungmn.handadeulbible.domain.backup.HandadeulMarkdownExporter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UserBackupAndMarkdownTest {

    @Test
    fun backupCodecRoundTripsAndRejectsInvalidInput() {
        val original = HandadeulBackupSnapshot(
            exportedAtEpochMs = 1_700_000_000_000L,
            bookmarks = listOf(BackupBookmarkItem(1, 1, 1, 100L)),
            memos = listOf(
                BackupMemoItem("m1", 1, 1, 1, 2, "창조 묵상", """{"version":1}""", 100L, 120L),
            ),
        )
        val encoded = HandadeulBackupCodec.encodeJson(original)
        val decoded = HandadeulBackupCodec.decodeJson(encoded).getOrThrow()
        assertEquals(original, decoded)

        assertTrue(HandadeulBackupCodec.decodeJson("   ").isFailure)
        assertTrue(HandadeulBackupCodec.decodeJson("{not-json").isFailure)
        assertTrue(
            HandadeulBackupCodec.decodeJson("""{"formatVersion":0,"exportedAtEpochMs":1}""").isFailure,
        )
    }

    @Test
    fun markdownExporterFormatsMemosSermonsBookmarksAndPlans() {
        val snapshot = HandadeulBackupSnapshot(
            exportedAtEpochMs = 100L,
            bookmarks = listOf(BackupBookmarkItem(1, 1, 3, 10L)),
            memos = listOf(
                BackupMemoItem("m1", 1, 1, 1, 2, "하나님의 창조", """{"strokes":[]}""", 10L, 20L),
            ),
            sermons = listOf(
                BackupSermonItem(
                    id = "s1",
                    title = "빛이 있으라",
                    speaker = "김목사님",
                    worshipType = "SUNDAY",
                    durationMs = 185_000L,
                    recordedAt = 50L,
                    applicationNote = "아침 말씀 묵상",
                    prayerRequest = "선교지 평안",
                    updatedAt = 60L,
                    passages = listOf(BackupSermonPassageItem("p1", "s1", 1, 1, chapterEnd = 2, verseStart = 29, verseEnd = 1)),
                    timestamps = listOf(BackupSermonTimestampItem("t1", "s1", 65_000L, "01:05", "핵심 예화", true, 55L)),
                ),
            ),
            readingPlans = listOf(
                BackupReadingPlanItem(
                    id = "rp1",
                    title = "1년 1독",
                    presetKey = "year_1",
                    bookIds = listOf(1),
                    startDate = "2026-01-01",
                    endDate = "2026-12-31",
                    dailyChapters = 4,
                    alarmEnabled = true,
                    alarmTime = "07:00",
                    isActive = true,
                    createdAt = 1L,
                    completedChapters = listOf(BackupReadingProgressItem(1, 1, 2L)),
                ),
            ),
        )

        val md = HandadeulMarkdownExporter.export(snapshot, mapOf(1 to "창세기"))
        assertTrue(md.contains("### 창세기 1:1~2"))
        assertTrue(md.contains("[손글씨 필기 포함]"))
        assertTrue(md.contains("### 빛이 있으라"))
        assertTrue(md.contains("창세기 1:29~2:1"))
        assertTrue(md.contains("[01:05] 핵심 예화"))
        assertTrue(md.contains("적용 · 구역 나눔: 아침 말씀 묵상"))
        assertTrue(md.contains("기도제목: 선교지 평안"))
        assertTrue(md.contains("- 창세기 1:3"))
        assertTrue(md.contains("1년 1독"))
    }
}
