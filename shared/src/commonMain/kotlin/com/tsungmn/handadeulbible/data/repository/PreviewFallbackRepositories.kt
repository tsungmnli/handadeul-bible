package com.tsungmn.handadeulbible.data.repository

import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BibleWindowTab
import com.tsungmn.handadeulbible.domain.model.ChapterSermonLink
import com.tsungmn.handadeulbible.domain.model.SermonDetailData
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.model.SermonRecordingItem
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
import com.tsungmn.handadeulbible.domain.model.BookIntroSection
import com.tsungmn.handadeulbible.domain.model.BookIntroduction
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.domain.model.DictionaryEntryDetail
import com.tsungmn.handadeulbible.domain.model.HomeShortcutCounts
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.domain.model.ParallelVerse
import com.tsungmn.handadeulbible.domain.model.ReadingPlanRecord
import com.tsungmn.handadeulbible.domain.model.ReadingPlanSummary
import com.tsungmn.handadeulbible.domain.model.RecentSermonSummary
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.VerseMemoItem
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
        LanguageInfo("en", "English", "LATIN", "ALPHABET", false, "noto_serif"),
        LanguageInfo("zh-Hans", "简体中文", "HAN", "PINYIN", false, "noto_serif_sc"),
    )

    override suspend fun getTranslations(languageCode: String?): List<TranslationInfo> = listOf(
        TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1),
        TranslationInfo("ko_krv_old", "ko", "개역한글", "한글", true, 1),
        TranslationInfo("ko_rnksv", "ko", "새번역", "새번", true, 1),
        TranslationInfo("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", true, 1),
        TranslationInfo("mn_2004", "mn", "Ариун Библи (2004)", "2004", true, 1),
        TranslationInfo("en_web", "en", "World English Bible", "WEB", true, 1),
        TranslationInfo("en_kjv", "en", "King James Version", "KJV", true, 1),
        TranslationInfo("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", true, 1),
    ).let { all ->
        if (languageCode == null) all else all.filter { it.languageCode == languageCode }
    }

    override suspend fun getLocalizedBooks(languageCode: String): List<BibleBookInfo> =
        com.tsungmn.handadeulbible.core.database.CanonicalBibleCatalog.books.map { b ->
            when (languageCode) {
                "mn" -> BibleBookInfo(b.id, b.testament, b.chapters, languageCode, b.mnFull, b.mnShort, b.mnSort)
                "en" -> BibleBookInfo(b.id, b.testament, b.chapters, languageCode, b.enFull, b.enShort, b.enSort)
                "zh-Hans" -> BibleBookInfo(b.id, b.testament, b.chapters, languageCode, b.zhFull, b.zhShort, b.zhSort)
                else -> BibleBookInfo(b.id, b.testament, b.chapters, languageCode, b.koFull, b.koShort, b.koSort)
            }
        }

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
    ): List<ParallelVerse> = when {
        bookId == 1 && chapter == 1 -> listOf(
            ParallelVerse(1, 1, 1, "태초에 하나님이 천지를 창조하시니라", if (secondaryTranslationId != null) "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ." else null),
            ParallelVerse(1, 1, 2, "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라", if (secondaryTranslationId != null) "Газар нь хэлбэржээгүй, хоосон төдийгүй оёоргүй гүний гадаргууд харанхуй бүрхэж байлаа." else null),
        )
        bookId == 2 && chapter == 25 -> listOf(
            ParallelVerse(2, 25, 10, "그들은 조각목으로 궤를 짜되 길이는 두 규빗 반, 너비는 한 규빗 반, 높이는 한 규빗 반이 되게 하고", if (secondaryTranslationId != null) "Тэд хуайс модоор хоёр тохой хагас урт, нэг тохой хагас өргөн, нэг тохой хагас өндөртэй авдар хийг." else null),
        )
        else -> emptyList()
    }

    override suspend fun getChapterMediaAttachments(
        bookId: Int,
        chapter: Int,
    ): List<VisualMediaAttachment> = if (bookId == 2 && chapter == 25) {
        listOf(
            VisualMediaAttachment(
                id = "ex_25_tabernacle_ark",
                bookId = 2,
                chapter = 25,
                verseStart = 10,
                verseEnd = 11,
                mediaType = "MODEL_3D",
                titleI18nJson = """{"ko":"언약궤 3D 구조"}""",
                descriptionI18nJson = """{"ko":"조각목과 순금으로 만든 언약궤의 규빗 크기와 재료 설명"}""",
                assetUrl = "placeholder://models/ark_of_the_covenant.glb",
                dimensionsMetaJson = """{"unit":"cubit","cubitToCm":45.7,"length":2.5,"width":1.5,"height":1.5}""",
            ),
        )
    } else emptyList()

    override suspend fun lookupDictionaryWord(
        sourceLang: String,
        targetLang: String,
        word: String,
    ): DictionaryEntryDetail? = null

    override suspend fun searchVerses(
        translationId: String,
        query: String,
    ): List<DailyVerse> = emptyList()

    override suspend fun getAvailableChapters(
        translationId: String,
        bookId: Int,
    ): List<Int> = when (bookId) {
        1 -> listOf(1)
        2 -> listOf(25)
        20 -> listOf(16)
        21 -> listOf(1)
        else -> emptyList()
    }

    override suspend fun getVerseNumbers(
        translationId: String,
        bookId: Int,
        chapter: Int,
    ): List<Int> = when {
        bookId == 1 && chapter == 1 -> listOf(1, 2, 3, 4, 5)
        bookId == 2 && chapter == 25 -> listOf(10, 11)
        else -> emptyList()
    }

    override suspend fun getBookIntroduction(
        bookId: Int,
        languageCode: String,
    ): BookIntroduction? = if (bookId == 21) {
        BookIntroduction(
            bookId = 21,
            languageCode = languageCode,
            title = "전도서 이해하기",
            sections = listOf(
                BookIntroSection(
                    heading = "생의 의미를 밝히는 책",
                    paragraphs = listOf("전도서는 하나님과 인간의 관계 회복을 통해 참된 삶의 의미를 보여줍니다."),
                ),
            ),
        )
    } else null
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

    override suspend fun getBookmarkedVerses(bookId: Int, chapter: Int): Set<Int> = emptySet()
    override suspend fun getHighlightedVerses(bookId: Int, chapter: Int): Map<Int, String> = emptyMap()
    override suspend fun setHighlight(
        bookId: Int,
        chapter: Int,
        verse: Int,
        colorKey: String?,
        timestampMs: Long,
    ) = Unit

    override suspend fun getChapterMemos(bookId: Int, chapter: Int): List<VerseMemoItem> = emptyList()
    override suspend fun getOverlappingMemos(
        bookId: Int,
        chapter: Int,
        verseStart: Int,
        verseEnd: Int,
    ): List<VerseMemoItem> = emptyList()

    override suspend fun saveMemo(
        id: String,
        bookId: Int,
        chapter: Int,
        verseStart: Int,
        verseEnd: Int,
        content: String,
        drawingStrokesJson: String?,
        timestampMs: Long,
    ) = Unit

    override suspend fun deleteMemo(id: String) = Unit
    override suspend fun getRelatedSermonCount(bookId: Int, chapter: Int): Int = 0
    override suspend fun getBibleWindows(): List<BibleWindowTab> = emptyList()
    override suspend fun saveBibleWindow(window: BibleWindowTab) = Unit
    override suspend fun deleteBibleWindow(id: String) = Unit
    override suspend fun setActiveBibleWindow(id: String, updatedAt: Long) = Unit

    override suspend fun getAllSermons(): List<SermonRecordingItem> = emptyList()
    override suspend fun getSermonDetail(sermonId: String): SermonDetailData? = null
    override suspend fun saveSermon(sermon: SermonRecordingItem) = Unit
    override suspend fun deleteSermon(sermonId: String) = Unit
    override suspend fun getRecentSpeakers(): List<String> = emptyList()
    override suspend fun addSermonPassage(passage: SermonPassageRef) = Unit
    override suspend fun deleteSermonPassage(passageId: String) = Unit
    override suspend fun saveSermonTimestamp(timestamp: SermonTimestampItem) = Unit
    override suspend fun deleteSermonTimestamp(timestampId: String) = Unit
    override suspend fun getSermonsForChapter(bookId: Int, chapter: Int): List<ChapterSermonLink> = emptyList()

    override suspend fun getAllReadingPlans(): List<ReadingPlanRecord> = emptyList()
    override suspend fun getActiveReadingPlan(): ReadingPlanRecord? = null
    override suspend fun createReadingPlan(plan: ReadingPlanRecord) = Unit
    override suspend fun setActiveReadingPlan(planId: String) = Unit
    override suspend fun deleteReadingPlan(planId: String) = Unit
    override suspend fun setReadingChapterCompleted(
        planId: String,
        bookId: Int,
        chapter: Int,
        completed: Boolean,
        timestampMs: Long,
    ) = Unit
    override suspend fun updateReadingPlanAlarm(planId: String, enabled: Boolean, alarmTime: String?) = Unit
}
