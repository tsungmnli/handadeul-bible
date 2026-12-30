package com.tsungmn.handadeulbible.domain.backup

import com.tsungmn.handadeulbible.domain.model.formatDurationMs
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupPreferenceItem(
    val key: String,
    val value: String,
    val updatedAt: Long,
)

@Serializable
data class BackupBookmarkItem(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val createdAt: Long,
)

@Serializable
data class BackupHighlightItem(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val colorKey: String,
    val createdAt: Long,
)

@Serializable
data class BackupMemoItem(
    val id: String,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int,
    val content: String,
    val drawingStrokesJson: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupBibleWindowItem(
    val id: String,
    val label: String? = null,
    val bookId: Int,
    val chapter: Int,
    val primaryTranslationId: String,
    val secondaryTranslationId: String? = null,
    val sortOrder: Int,
    val isActive: Boolean,
    val updatedAt: Long,
)

@Serializable
data class BackupReadingProgressItem(
    val bookId: Int,
    val chapter: Int,
    val completedAt: Long,
)

@Serializable
data class BackupReadingPlanItem(
    val id: String,
    val title: String,
    val presetKey: String? = null,
    val bookIds: List<Int> = emptyList(),
    val startDate: String,
    val endDate: String,
    val dailyChapters: Int,
    val alarmEnabled: Boolean,
    val alarmTime: String? = null,
    val isActive: Boolean,
    val createdAt: Long,
    val completedChapters: List<BackupReadingProgressItem> = emptyList(),
)

@Serializable
data class BackupSermonPassageItem(
    val id: String,
    val sermonId: String,
    val bookId: Int,
    val chapter: Int,
    val chapterEnd: Int? = null,
    val verseStart: Int? = null,
    val verseEnd: Int? = null,
)

@Serializable
data class BackupSermonTimestampItem(
    val id: String,
    val sermonId: String,
    val offsetMs: Long,
    val label: String? = null,
    val note: String? = null,
    val isBookmarked: Boolean = true,
    val createdAt: Long,
)

@Serializable
data class BackupSermonItem(
    val id: String,
    val title: String? = null,
    val speaker: String? = null,
    val worshipType: String = "SUNDAY",
    val sourceLang: String = "ko",
    val audioPath: String = "",
    val durationMs: Long = 0L,
    val recordedAt: Long,
    val transcriptText: String? = null,
    val aiSummaryJson: String? = null,
    val applicationNote: String? = null,
    val prayerRequest: String? = null,
    val updatedAt: Long,
    val passages: List<BackupSermonPassageItem> = emptyList(),
    val timestamps: List<BackupSermonTimestampItem> = emptyList(),
)

@Serializable
data class BackupVocabularyItem(
    val id: String,
    val dictionaryEntryId: String,
    val sourceBookId: Int? = null,
    val sourceChapter: Int? = null,
    val sourceVerse: Int? = null,
    val masteryLevel: Int = 0,
    val createdAt: Long,
)

@Serializable
data class BackupHymnUserItem(
    val id: String,
    val itemType: String,
    val hymnId: String? = null,
    val externalTitle: String? = null,
    val externalUrl: String? = null,
    val personalNote: String? = null,
    val updatedAt: Long,
)

@Serializable
data class HandadeulBackupSnapshot(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val exportedAtEpochMs: Long,
    val preferences: List<BackupPreferenceItem> = emptyList(),
    val bookmarks: List<BackupBookmarkItem> = emptyList(),
    val highlights: List<BackupHighlightItem> = emptyList(),
    val memos: List<BackupMemoItem> = emptyList(),
    val bibleWindows: List<BackupBibleWindowItem> = emptyList(),
    val readingPlans: List<BackupReadingPlanItem> = emptyList(),
    val sermons: List<BackupSermonItem> = emptyList(),
    val vocabularyItems: List<BackupVocabularyItem> = emptyList(),
    val hymnUserItems: List<BackupHymnUserItem> = emptyList(),
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 1
    }
}

object HandadeulBackupCodec {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encodeJson(snapshot: HandadeulBackupSnapshot): String =
        json.encodeToString(snapshot)

    fun decodeJson(raw: String): Result<HandadeulBackupSnapshot> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "백업 JSON 내용이 비어 있습니다." }
        val decoded = json.decodeFromString<HandadeulBackupSnapshot>(trimmed)
        require(decoded.formatVersion >= 1) { "지원하지 않는 백업 버전입니다 (${decoded.formatVersion})." }
        decoded
    }
}

object HandadeulMarkdownExporter {
    fun export(
        snapshot: HandadeulBackupSnapshot,
        bookNamesById: Map<Int, String>,
    ): String = buildString {
        appendLine("# 한다들성경 기록 내보내기")
        appendLine()

        appendLine("## 말씀 메모 (${snapshot.memos.size})")
        if (snapshot.memos.isEmpty()) {
            appendLine("- 저장된 메모가 없습니다.")
        } else {
            snapshot.memos.forEach { memo ->
                val bookName = bookNamesById[memo.bookId] ?: "성경"
                val ref = if (memo.verseStart == memo.verseEnd) {
                    "$bookName ${memo.chapter}:${memo.verseStart}"
                } else {
                    "$bookName ${memo.chapter}:${memo.verseStart}~${memo.verseEnd}"
                }
                appendLine("### $ref")
                if (memo.content.isNotBlank()) {
                    appendLine(memo.content.trim())
                }
                if (!memo.drawingStrokesJson.isNullOrBlank()) {
                    appendLine("[손글씨 필기 포함]")
                }
                appendLine()
            }
        }
        appendLine()

        appendLine("## 설교 기록 (${snapshot.sermons.size})")
        if (snapshot.sermons.isEmpty()) {
            appendLine("- 저장된 설교 기록이 없습니다.")
        } else {
            snapshot.sermons.forEach { sermon ->
                val title = sermon.title?.takeIf { it.isNotBlank() } ?: "제목 없는 설교"
                appendLine("### $title")
                val meta = buildList {
                    add(sermon.worshipType)
                    if (!sermon.speaker.isNullOrBlank()) add(sermon.speaker)
                    add(formatDurationMs(sermon.durationMs))
                }.joinToString(" · ")
                appendLine("- $meta")
                if (sermon.passages.isNotEmpty()) {
                    val passageText = sermon.passages.joinToString(", ") { p ->
                        val book = bookNamesById[p.bookId] ?: "성경"
                        val chEnd = p.chapterEnd?.takeIf { it != p.chapter }
                        when {
                            chEnd != null && p.verseStart != null && p.verseEnd != null ->
                                "$book ${p.chapter}:${p.verseStart}~$chEnd:${p.verseEnd}"
                            chEnd != null -> "$book ${p.chapter}~${chEnd}장"
                            p.verseStart == null -> "$book ${p.chapter}장"
                            p.verseEnd == null || p.verseEnd == p.verseStart -> "$book ${p.chapter}:${p.verseStart}"
                            else -> "$book ${p.chapter}:${p.verseStart}~${p.verseEnd}"
                        }
                    }
                    appendLine("- 본문: $passageText")
                }
                if (sermon.timestamps.isNotEmpty()) {
                    appendLine("- 타임스탬프:")
                    sermon.timestamps.forEach { ts ->
                        val label = ts.label?.takeIf { it.isNotBlank() } ?: formatDurationMs(ts.offsetMs)
                        val note = ts.note?.takeIf { it.isNotBlank() } ?: "중요 시점"
                        appendLine("  - [$label] $note")
                    }
                }
                if (!sermon.applicationNote.isNullOrBlank()) {
                    appendLine("- 적용 · 구역 나눔: ${sermon.applicationNote.trim()}")
                }
                if (!sermon.prayerRequest.isNullOrBlank()) {
                    appendLine("- 기도제목: ${sermon.prayerRequest.trim()}")
                }
                appendLine()
            }
        }
        appendLine()

        appendLine("## 북마크 (${snapshot.bookmarks.size})")
        if (snapshot.bookmarks.isEmpty()) {
            appendLine("- 저장된 북마크가 없습니다.")
        } else {
            snapshot.bookmarks.forEach { bm ->
                val bookName = bookNamesById[bm.bookId] ?: "성경"
                appendLine("- $bookName ${bm.chapter}:${bm.verse}")
            }
        }
        appendLine()

        appendLine("## 성경 통독 현황 (${snapshot.readingPlans.size})")
        if (snapshot.readingPlans.isEmpty()) {
            appendLine("- 진행 중인 통독 계획이 없습니다.")
        } else {
            snapshot.readingPlans.forEach { plan ->
                val stateLabel = if (plan.isActive) "진행 중" else "보관"
                appendLine(
                    "- **${plan.title}** ($stateLabel) · ${plan.completedChapters.size}장 완료 · ${plan.startDate} ~ ${plan.endDate}",
                )
            }
        }
    }.trimEnd() + "\n"
}
