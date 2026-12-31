package com.tsungmn.handadeulbible.data.repository

import com.tsungmn.handadeulbible.domain.backup.HandadeulBackupSnapshot
import com.tsungmn.handadeulbible.domain.model.AppendixEntry
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BibleVerseInsert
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
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.domain.model.HymnUserRecord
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
        LanguageInfo("en", "English", "LATIN", "ALPHABET", false, "noto_serif"),
        LanguageInfo("ja", "日本語", "CJK", "KANA", false, "noto_serif_jp"),
        LanguageInfo("zh-Hant", "繁體中文", "HAN", "PINYIN", false, "noto_serif_tc"),
        LanguageInfo("zh-Hans", "简体中文", "HAN", "PINYIN", false, "noto_serif_sc"),
        LanguageInfo("mn", "Монгол хэл", "CYRILLIC", "ALPHABET", false, "noto_serif"),
    )

    override suspend fun getTranslations(languageCode: String?): List<TranslationInfo> = listOf(
        TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1),
        TranslationInfo("ko_krv_old", "ko", "개역한글", "한글", true, 1),
        TranslationInfo("ko_rnksv", "ko", "새번역", "새번", true, 1),
        TranslationInfo("en_web", "en", "World English Bible", "WEB", true, 1),
        TranslationInfo("en_kjv", "en", "King James Version", "KJV", true, 1),
        TranslationInfo("ja_kougo", "ja", "口語訳", "口語", true, 1),
        TranslationInfo("zh_cuv_t", "zh-Hant", "和合本 (繁體)", "和繁", true, 1),
        TranslationInfo("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", true, 1),
        TranslationInfo("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", true, 1),
        TranslationInfo("mn_2004", "mn", "Ариун Библи (2004)", "2004", true, 1),
    ).let { all ->
        if (languageCode == null) all else all.filter { it.languageCode == languageCode }
    }

    override suspend fun getLocalizedBooks(languageCode: String): List<BibleBookInfo> =
        com.tsungmn.handadeulbible.core.database.CanonicalBibleCatalog.books.map { b ->
            when (languageCode) {
                "en" -> BibleBookInfo(b.id, b.testament, b.chapters, languageCode, b.enFull, b.enShort, b.enSort)
                "ja" -> BibleBookInfo(b.id, b.testament, b.chapters, languageCode, b.jaFull, b.jaShort, b.jaSort)
                "zh-Hans" -> BibleBookInfo(b.id, b.testament, b.chapters, languageCode, b.zhFull, b.zhShort, b.zhSort)
                "zh-Hant" -> BibleBookInfo(b.id, b.testament, b.chapters, languageCode, b.zhHantFull, b.zhHantShort, b.zhHantSort)
                "mn" -> BibleBookInfo(b.id, b.testament, b.chapters, languageCode, b.mnFull, b.mnShort, b.mnSort)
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

    override suspend fun getAppendixEntries(languageCode: String): List<AppendixEntry> = when (languageCode) {
        "mn" -> listOf(
            AppendixEntry("apostles_creed", "mn", "CREED", "Элч нарын итгэлийн тунхаг", "Би тэнгэр ба газрыг бүтээгч Төгс хүчит Эцэг Бурханд итгэнэ.", 1),
            AppendixEntry("lords_prayer", "mn", "PRAYER", "Эзэний залбирал", "Тэнгэр дэх бидний Эцэг минь, Таны нэр ариунаар дуурсгагдаг.", 2),
        )
        "en" -> listOf(
            AppendixEntry("apostles_creed", "en", "CREED", "Apostles' Creed", "I believe in God, the Father Almighty, Creator of heaven and earth.", 1),
            AppendixEntry("lords_prayer", "en", "PRAYER", "The Lord's Prayer", "Our Father in heaven, hallowed be Your name.", 2),
        )
        "ja" -> listOf(
            AppendixEntry("apostles_creed", "ja", "CREED", "使徒信条", "われは天地の造り主、全能の父なる神を信ず。", 1),
            AppendixEntry("lords_prayer", "ja", "PRAYER", "主の祈り", "天にまします我らの父よ、願わくは御名をあがめさせたまえ。", 2),
        )
        "zh-Hans" -> listOf(
            AppendixEntry("apostles_creed", "zh-Hans", "CREED", "使徒信经", "我信上帝，全能的父，创造天地的主。", 1),
            AppendixEntry("lords_prayer", "zh-Hans", "PRAYER", "主祷文", "我们在天上的父，愿人都尊你的名为圣。", 2),
        )
        "zh-Hant" -> listOf(
            AppendixEntry("apostles_creed", "zh-Hant", "CREED", "使徒信經", "我信上帝，全能的父，創造天地的主。", 1),
            AppendixEntry("lords_prayer", "zh-Hant", "PRAYER", "主禱文", "我們在天上的父，願人都尊你的名為聖。", 2),
        )
        else -> listOf(
            AppendixEntry("apostles_creed", "ko", "CREED", "사도신경", "전능하사 천지를 만드신 하나님 아버지를 내가 믿사오며...", 1),
            AppendixEntry("lords_prayer", "ko", "PRAYER", "주기도문", "하늘에 계신 우리 아버지여 이름이 거룩히 여김을 받으시오며...", 2),
            AppendixEntry("ten_commandments", "ko", "LAW", "십계명", "제1계명 너는 나 외에는 다른 신들을 네게 두지 말라\n제2계명 너를 위하여 새긴 우상을 만들지 말라", 3),
            AppendixEntry("responsive_reading", "ko", "RESPONSIVE", "교독문", "인도자: 여호와는 나의 목자시니 내게 부족함이 없으리로다\n회중: 그가 나를 푸른 풀밭에 누이시며 쉴 만한 물 가로 인도하시는도다", 4),
        )
    }

    private val previewHymns = mutableListOf(
        HymnItem("hymn_ko_1", 1, "ko", "만복의 근원 하나님", "시 100:1-2", "1. 만복의 근원 하나님 온 백성 찬송드리고\n저 천사여 찬송하세 찬송 성부 성자 성령 아멘", true),
        HymnItem("hymn_ko_115", 115, "ko", "기쁘다 구주 오셨네", "눅 2:10", "1. 기쁘다 구주 오셨네 만백성 맞으라\n온 교회여 다 일어나 다 찬양하여라\n다 찬양하여라 다 찬양 찬양하여라\n\n2. 구세주 탄생했으니 찬양하여라\n세상의 만물들아 다 화답하여라\n다 화답하여라 다 화답 화답하여라", true),
        HymnItem("hymn_ko_122", 122, "ko", "참 반가운 성도여", "눅 2:15", "1. 참 반가운 성도여 다 이리 와서\n베들레헴 성내에 가 봅시다\n\n후렴. 왕 되신 주께 경배하세\n왕 되신 주께 경배하세", true),
        HymnItem("hymn_ko_126", 126, "ko", "천사 찬송하기를", "눅 2:14", "1. 천사 찬송하기를 거룩하신 구주께\n영광 돌려보내세 구주 오늘 나셨네", true),
        HymnItem("hymn_ko_305", 305, "ko", "나 같은 죄인 살리신", "엡 2:8", "1. 나 같은 죄인 살리신 주 은혜 놀라워\n잃었던 생명 찾았고 광명을 얻었네\n\n2. 큰 죄악에서 건지신 주 은혜 고마워\n나 처음 믿은 그 시간 귀하고 귀하다", true),
        HymnItem("hymn_ko_405", 405, "ko", "주의 친절한 팔에 안기세", "신 33:27", "1. 주의 친절한 팔에 안기세 우리 맘이 평안하리니\n항상 기쁘고 복이 되겠네 영원하신 팔에 안기세", true),
        HymnItem("hymn_ko_545", 545, "ko", "이 눈에 아무 증거 아니 뵈어도", "히 11:1", "1. 이 눈에 아무 증거 아니 뵈어도\n믿음만을 가지고서 늘 걸으며", true),
        HymnItem("hymn_ko_620", 620, "ko", "여기에 모인 우리", "마 18:20", "1. 여기에 모인 우리 주의 은총 받은 자여라\n주께서 이 자리에 함께 계심을 아노라", true),
    )

    override suspend fun getHymns(languageCode: String): List<HymnItem> =
        previewHymns.filter { it.languageCode == languageCode }.sortedBy { it.number }

    override suspend fun getHymnById(id: String): HymnItem? =
        previewHymns.firstOrNull { it.id == id }

    override suspend fun importHymnPack(hymns: List<HymnItem>) {
        hymns.forEach { incoming ->
            val idx = previewHymns.indexOfFirst { it.id == incoming.id }
            if (idx >= 0) previewHymns[idx] = incoming else previewHymns.add(incoming)
        }
    }

    private val previewInstalledVerses = mutableMapOf<String, Int>()

    override suspend fun installTranslationPack(
        translationId: String,
        verses: List<BibleVerseInsert>,
        downloadedAtEpochMs: Long,
    ) {
        previewInstalledVerses[translationId] = verses.size
    }

    override suspend fun uninstallTranslationPack(translationId: String) {
        previewInstalledVerses.remove(translationId)
    }

    override suspend fun getVerseCount(translationId: String): Int =
        previewInstalledVerses[translationId] ?: 0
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
    override suspend fun exportUserBackupSnapshot(exportedAtEpochMs: Long): HandadeulBackupSnapshot =
        HandadeulBackupSnapshot(exportedAtEpochMs = exportedAtEpochMs)
    override suspend fun restoreUserBackupSnapshot(snapshot: HandadeulBackupSnapshot) = Unit

    private val previewHymnRecords = mutableListOf<HymnUserRecord>()

    override suspend fun getHymnUserItems(): List<HymnUserRecord> =
        previewHymnRecords.sortedByDescending { it.updatedAt }

    override suspend fun upsertHymnUserItem(item: HymnUserRecord) {
        val idx = previewHymnRecords.indexOfFirst { it.id == item.id }
        if (idx >= 0) previewHymnRecords[idx] = item else previewHymnRecords.add(item)
    }

    override suspend fun deleteHymnUserItem(id: String) {
        previewHymnRecords.removeAll { it.id == id }
    }

    override suspend fun deleteHymnUserItemByTypeAndHymnId(itemType: String, hymnId: String) {
        previewHymnRecords.removeAll { it.itemType == itemType && it.hymnId == hymnId }
    }
}
