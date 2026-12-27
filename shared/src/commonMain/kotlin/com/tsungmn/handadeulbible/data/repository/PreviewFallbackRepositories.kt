package com.tsungmn.handadeulbible.data.repository

import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.domain.model.DictionaryEntryDetail
import com.tsungmn.handadeulbible.domain.model.HomeShortcutCounts
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.domain.model.ParallelVerse
import com.tsungmn.handadeulbible.domain.model.ReadingPlanSummary
import com.tsungmn.handadeulbible.domain.model.RecentSermonSummary
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.VisualMediaAttachment
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import com.tsungmn.handadeulbible.domain.repository.UserRepository

/**
 * Compose @Preview 등 네이티브 SQLite 컨텍스트가 없는 환경에서 사용하는 경량 인메모리 폴백 저장소
 */
class PreviewContentRepository : ContentRepository {
    override suspend fun getLanguages(): List<LanguageInfo> = listOf(
        LanguageInfo("ko", "한국어", "HANGUL", "CHOSEONG", false, "noto_serif_kr"),
        LanguageInfo("mn", "Монгол хэл", "CYRILLIC", "ALPHABET", false, "noto_serif"),
    )

    override suspend fun getTranslations(languageCode: String?): List<TranslationInfo> = listOf(
        TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1),
        TranslationInfo("mn_mbs", "mn", "Ариун Библи", "MBS", true, 1),
    )

    override suspend fun getLocalizedBooks(languageCode: String): List<BibleBookInfo> = listOf(
        BibleBookInfo(1, "OT", 50, languageCode, "창세기", "창", "ㅊ"),
        BibleBookInfo(20, "OT", 31, languageCode, "잠언", "잠", "ㅈ"),
    )

    override suspend fun getVerse(
        translationId: String,
        bookId: Int,
        chapter: Int,
        verse: Int,
    ): DailyVerse = when {
        translationId.startsWith("mn") -> DailyVerse(
            translationId = "mn_mbs",
            languageCode = "mn",
            bookId = 20,
            bookName = "Сургаалт үгс",
            shortBookName = "Сур",
            chapter = 16,
            verse = 9,
            text = "Хүн зүрхэндээ өөрийн замыг төлөвлөвч, Түүний алхмыг ЭЗЭН чиглүүлдэг.",
        )
        else -> DailyVerse(
            translationId = "ko_krv",
            languageCode = "ko",
            bookId = 20,
            bookName = "잠언",
            shortBookName = "잠",
            chapter = 16,
            verse = 9,
            text = "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라",
        )
    }

    override suspend fun getParallelChapter(
        primaryTranslationId: String,
        secondaryTranslationId: String?,
        bookId: Int,
        chapter: Int,
    ): List<ParallelVerse> = emptyList()

    override suspend fun getChapterMediaAttachments(
        bookId: Int,
        chapter: Int,
    ): List<VisualMediaAttachment> = emptyList()

    override suspend fun lookupDictionaryWord(
        sourceLang: String,
        targetLang: String,
        word: String,
    ): DictionaryEntryDetail? = null
}

class PreviewUserRepository : UserRepository {
    override suspend fun getActiveReadingPlanSummary(): ReadingPlanSummary? = null
    override suspend fun getLatestSermonSummary(): RecentSermonSummary? = null
    override suspend fun getHomeShortcutCounts(): HomeShortcutCounts = HomeShortcutCounts()
    override suspend fun getPreference(key: String): String? = null
    override suspend fun setPreference(key: String, value: String, updatedAtEpochMs: Long) = Unit
    override suspend fun toggleBookmark(
        bookId: Int,
        chapter: Int,
        verse: Int,
        enabled: Boolean,
        timestampMs: Long,
    ) = Unit
}
