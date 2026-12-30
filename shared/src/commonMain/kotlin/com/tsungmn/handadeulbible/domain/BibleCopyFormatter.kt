package com.tsungmn.handadeulbible.domain

import androidx.compose.runtime.Immutable

enum class CopyReferencePosition {
    TOP,
    BOTTOM,
    NONE,
}

@Immutable
data class BibleCopyFormatSettings(
    val useShortBookName: Boolean = false,
    val includeVerseNumbers: Boolean = true,
    val includeSecondaryTranslation: Boolean = true,
    val referencePosition: CopyReferencePosition = CopyReferencePosition.TOP,
)

data class CopyVerseEntry(
    val verseNumber: Int,
    val primaryText: String,
    val secondaryText: String?,
)

object BibleCopyFormatter {
    fun format(
        bookFullName: String,
        bookShortName: String,
        chapter: Int,
        entries: List<CopyVerseEntry>,
        settings: BibleCopyFormatSettings,
    ): String {
        if (entries.isEmpty()) return ""
        val sorted = entries.sortedBy { it.verseNumber }
        val bookLabel = if (settings.useShortBookName) bookShortName else bookFullName
        val rangeText = if (sorted.size == 1) {
            "${sorted.first().verseNumber}"
        } else {
            "${sorted.first().verseNumber}~${sorted.last().verseNumber}"
        }
        val referenceLine = "$bookLabel $chapter:$rangeText"

        val bodyLines = sorted.map { entry ->
            val primary = if (settings.includeVerseNumbers) {
                "${entry.verseNumber} ${entry.primaryText}"
            } else {
                entry.primaryText
            }
            if (settings.includeSecondaryTranslation && !entry.secondaryText.isNullOrBlank()) {
                "$primary\n${entry.secondaryText}"
            } else {
                primary
            }
        }
        val body = bodyLines.joinToString("\n")

        return when (settings.referencePosition) {
            CopyReferencePosition.TOP -> "$referenceLine\n$body"
            CopyReferencePosition.BOTTOM -> "$body\n- $referenceLine"
            CopyReferencePosition.NONE -> body
        }
    }
}
