package com.tsungmn.handadeulbible.domain.sync

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.domain.model.SermonDetailData
import com.tsungmn.handadeulbible.domain.model.formatDurationMs

@Immutable
data class SmallGroupShareOptions(
    val includePassages: Boolean = true,
    val includeApplication: Boolean = true,
    val includePrayer: Boolean = true,
    val includeTimestamps: Boolean = false,
)

/**
 * 구역예배 설교 노트 · 기도제목 공유 텍스트 포맷터 (Phase 6.3)
 * - 카카오톡/메신저에서 즉시 읽기 쉬운 간결한 텍스트 구성
 */
object SmallGroupShareFormatter {

    fun format(
        detail: SermonDetailData,
        worshipTypeLabel: String,
        applicationNoteOverride: String? = null,
        prayerRequestOverride: String? = null,
        options: SmallGroupShareOptions = SmallGroupShareOptions(),
    ): String = buildString {
        val sermon = detail.sermon
        val title = sermon.title?.takeIf { it.isNotBlank() } ?: "제목 없는 설교"
        appendLine("[$worshipTypeLabel] $title")
        if (!sermon.speaker.isNullOrBlank()) {
            appendLine("설교자: ${sermon.speaker}")
        }

        if (options.includePassages && detail.passages.isNotEmpty()) {
            appendLine("본문: ${detail.passages.joinToString(", ") { it.displayLabel }}")
        }

        val applicationText = (applicationNoteOverride ?: sermon.applicationNote).orEmpty().trim()
        if (options.includeApplication && applicationText.isNotEmpty()) {
            appendLine()
            appendLine("■ 말씀 적용 · 구역 나눔")
            appendLine(applicationText)
        }

        val prayerText = (prayerRequestOverride ?: sermon.prayerRequest).orEmpty().trim()
        if (options.includePrayer && prayerText.isNotEmpty()) {
            appendLine()
            appendLine("■ 기도제목")
            appendLine(prayerText)
        }

        if (options.includeTimestamps && detail.timestamps.isNotEmpty()) {
            appendLine()
            appendLine("■ 주요 시점 메모")
            detail.timestamps.forEach { ts ->
                val timeLabel = ts.label?.takeIf { it.isNotBlank() } ?: formatDurationMs(ts.offsetMs)
                val note = ts.note?.takeIf { it.isNotBlank() } ?: "중요 시점"
                appendLine("- [$timeLabel] $note")
            }
        }

        appendLine()
        appendLine("— 한다들성경 구역 나눔 (${buildShareLinkSlug(sermon.id)})")
    }.trimEnd()

    fun buildShareLinkSlug(sermonId: String): String = "handadeul://sermon/share/$sermonId"
}
