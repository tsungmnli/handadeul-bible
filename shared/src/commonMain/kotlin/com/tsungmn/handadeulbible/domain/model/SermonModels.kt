package com.tsungmn.handadeulbible.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class WorshipType(
    val code: String,
    val label: String,
    val isDefault: Boolean = false,
) {
    companion object {
        val SUNDAY = WorshipType(code = "SUNDAY", label = "주일예배", isDefault = true)
        val CELL = WorshipType(code = "CELL", label = "구역예배", isDefault = true)
        val DEFAULTS: List<WorshipType> = listOf(SUNDAY, CELL)

        private val LEGACY_LABELS = mapOf(
            "SUNDAY" to "주일예배",
            "CELL" to "구역예배",
            "WEDNESDAY" to "수요예배",
            "DAWN" to "새벽기도",
            "ETC" to "기타",
        )

        fun fromCode(
            code: String?,
            customTypes: List<WorshipType> = emptyList(),
        ): WorshipType {
            val raw = code?.trim().orEmpty()
            if (raw.isEmpty()) return SUNDAY
            DEFAULTS.firstOrNull { it.code == raw || it.label == raw }?.let { return it }
            customTypes.firstOrNull { it.code == raw || it.label == raw }?.let { return it }
            LEGACY_LABELS[raw]?.let { mapped ->
                return WorshipType(code = raw, label = mapped, isDefault = false)
            }
            return WorshipType(code = raw, label = raw, isDefault = false)
        }

        fun custom(label: String): WorshipType {
            val cleaned = label.trim()
            return WorshipType(code = cleaned, label = cleaned, isDefault = false)
        }
    }
}

@Immutable
data class SermonPassageRef(
    val id: String,
    val sermonId: String,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int? = null,
    val verseEnd: Int? = null,
    val chapterEnd: Int? = null,
    val displayLabel: String = "",
)

@Immutable
data class SermonTimestampItem(
    val id: String,
    val sermonId: String,
    val offsetMs: Long,
    val label: String? = null,
    val note: String? = null,
    val isBookmarked: Boolean = true,
    val createdAt: Long = 0L,
)

@Immutable
data class SermonRecordingItem(
    val id: String,
    val title: String,
    val speaker: String? = null,
    val worshipType: WorshipType = WorshipType.SUNDAY,
    val sourceLang: String = "ko",
    val audioPath: String,
    val durationMs: Long = 0L,
    val recordedAt: Long,
    val transcriptText: String? = null,
    val aiSummaryJson: String? = null,
    val applicationNote: String? = null,
    val prayerRequest: String? = null,
    val updatedAt: Long = recordedAt,
    val passages: List<SermonPassageRef> = emptyList(),
    val timestampCount: Int = 0,
)

@Immutable
data class ChapterSermonLink(
    val id: String,
    val title: String,
    val speaker: String?,
    val worshipType: WorshipType,
    val recordedAt: Long,
    val durationMs: Long,
    val chapterStart: Int = 1,
    val chapterEnd: Int? = null,
    val verseStart: Int? = null,
    val verseEnd: Int? = null,
) {
    fun anchorVerseIn(viewingChapter: Int): Int? = when {
        verseStart == null -> null
        viewingChapter > chapterStart -> 1
        else -> verseStart
    }

    fun rangeLabel(viewingChapter: Int): String {
        val resolvedEndChapter = chapterEnd?.takeIf { it != chapterStart }
        return when {
            resolvedEndChapter != null && verseStart != null && verseEnd != null ->
                "$chapterStart:$verseStart~$resolvedEndChapter:$verseEnd"
            resolvedEndChapter != null ->
                "${chapterStart}~${resolvedEndChapter}장"
            verseStart == null ->
                "${viewingChapter}장 전체"
            verseEnd == null || verseEnd == verseStart ->
                "${verseStart}절"
            else ->
                "${verseStart}~${verseEnd}절"
        }
    }
}

@Immutable
data class SermonDetailData(
    val sermon: SermonRecordingItem,
    val passages: List<SermonPassageRef>,
    val timestamps: List<SermonTimestampItem>,
)

fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val mm = minutes.toString().padStart(2, '0')
    val ss = seconds.toString().padStart(2, '0')
    return if (hours > 0L) "$hours:$mm:$ss" else "$mm:$ss"
}
