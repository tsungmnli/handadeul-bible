package com.tsungmn.handadeulbible.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class LanguageInfo(
    val code: String,
    val nativeName: String,
    val scriptType: String,
    val sortStrategy: String,
    val isRtl: Boolean,
    val defaultFontKey: String,
)

@Immutable
data class TranslationInfo(
    val id: String,
    val languageCode: String,
    val name: String,
    val abbreviation: String,
    val isBundled: Boolean,
    val packVersion: Int,
    val downloadedAt: Long? = null,
    val isDownloadable: Boolean = false,
    val estimatedSizeMb: Float? = null,
) {
    val isInstalled: Boolean
        get() = isBundled || downloadedAt != null
}

@Immutable
data class BibleVerseInsert(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val text: String,
)

@Immutable
data class BibleBookInfo(
    val bookId: Int,
    val testament: String,
    val chapterCount: Int,
    val languageCode: String,
    val fullName: String,
    val shortName: String,
    val sortGroup: String,
)

@Immutable
data class DailyVerse(
    val translationId: String,
    val languageCode: String,
    val bookId: Int,
    val bookName: String,
    val shortBookName: String,
    val chapter: Int,
    val verse: Int,
    val text: String,
) {
    val formattedReference: String
        get() = when (languageCode) {
            "ko" -> "$bookName ${chapter}장 ${verse}절"
            "mn" -> "$bookName $chapter:$verse"
            "ja", "zh-Hans", "zh-Hant" -> "$bookName $chapter:$verse"
            else -> "$bookName $chapter:$verse"
        }
}

@Immutable
data class ParallelVerse(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val primaryText: String,
    val secondaryText: String?,
)

@Immutable
data class VisualMediaAttachment(
    val id: String,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int,
    val mediaType: String,
    val titleI18nJson: String,
    val descriptionI18nJson: String?,
    val assetUrl: String,
    val dimensionsMetaJson: String?,
)

@Immutable
data class DictionaryEntryDetail(
    val id: String,
    val sourceLang: String,
    val targetLang: String,
    val word: String,
    val reading: String?,
    val meaning: String,
    val originType: String,
    val morphemes: List<MorphemePart> = emptyList(),
)

@Immutable
data class MorphemePart(
    val position: Int,
    val role: String?,
    val word: String,
    val reading: String?,
    val meaning: String,
)

@Immutable
data class BookIntroSection(
    val heading: String,
    val paragraphs: List<String>,
)

@Immutable
data class BookIntroduction(
    val bookId: Int,
    val languageCode: String,
    val title: String,
    val sections: List<BookIntroSection>,
)

@Immutable
data class VerseMemoItem(
    val id: String,
    val bookId: Int,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int,
    val content: String,
    val drawingStrokesJson: String? = null,
    val updatedAt: Long,
)

@Immutable
data class BibleWindowTab(
    val id: String,
    val label: String?,
    val bookId: Int,
    val chapter: Int,
    val primaryTranslationId: String,
    val secondaryTranslationId: String?,
    val sortOrder: Int,
    val isActive: Boolean,
    val updatedAt: Long,
)

@Immutable
data class AppendixEntry(
    val slug: String,
    val languageCode: String,
    val category: String,
    val title: String,
    val body: String,
    val sortOrder: Int,
)
