package com.tsungmn.handadeulbible.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.tsungmn.handadeulbible.data.repository.SqlDelightContentRepository
import com.tsungmn.handadeulbible.data.repository.SqlDelightUserRepository
import com.tsungmn.handadeulbible.db.content.ContentDatabase
import com.tsungmn.handadeulbible.db.user.UserDatabase
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DualDatabaseTest {

    private fun createContentDb(): ContentDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        ContentDatabase.Schema.create(driver)
        return ContentDatabase(driver)
    }

    private fun createUserDb(): UserDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        UserDatabase.Schema.create(driver)
        return UserDatabase(driver)
    }

    @Test
    fun seederIsIdempotentAndLoadsFourLanguages() = runBlocking {
        val db = createContentDb()
        SampleContentSeeder.seedIfNeeded(db)
        SampleContentSeeder.seedIfNeeded(db)

        val repo = SqlDelightContentRepository(db)
        val languages = repo.getLanguages().map { it.code }.toSet()
        assertEquals(setOf("ko", "mn", "en", "zh-Hans"), languages)

        val translations = repo.getTranslations()
        assertEquals(10, translations.size)
        assertEquals(3, translations.count { it.languageCode == "ko" })
        assertEquals(2, translations.count { it.languageCode == "mn" })
        assertEquals(3, translations.count { it.languageCode == "en" })
        assertEquals(2, translations.count { it.languageCode == "zh-Hans" })
        val koBooks = repo.getLocalizedBooks("ko")
        assertEquals(66, koBooks.size)
        assertEquals(39, koBooks.count { it.testament == "OT" })
        assertEquals(27, koBooks.count { it.testament == "NT" })
        assertEquals(150, koBooks.first { it.bookId == 19 }.chapterCount)
        assertEquals(66, repo.getLocalizedBooks("mn").size)
        assertEquals(66, repo.getLocalizedBooks("en").size)
        assertEquals(66, repo.getLocalizedBooks("zh-Hans").size)
        assertEquals("Эхлэл", repo.getLocalizedBooks("mn").first().fullName)
    }

    @Test
    fun parallelVersesAndDailyVerseWorkAcrossLanguages() = runBlocking {
        val db = createContentDb()
        SampleContentSeeder.seedIfNeeded(db)
        val repo = SqlDelightContentRepository(db)

        val koDaily = repo.getVerse("ko_krv", bookId = 20, chapter = 16, verse = 9)
        assertNotNull(koDaily)
        assertEquals("잠언 16장 9절", koDaily.formattedReference)

        val mnDaily = repo.getVerse("mn_mbs", bookId = 20, chapter = 16, verse = 9)
        assertNotNull(mnDaily)
        assertTrue(mnDaily.text.contains("ЭЗЭН"))

        val parallel = repo.getParallelChapter(
            primaryTranslationId = "ko_krv",
            secondaryTranslationId = "mn_mbs",
            bookId = 1,
            chapter = 1,
        )
        assertEquals(5, parallel.size)
        assertEquals("태초에 하나님이 천지를 창조하시니라", parallel.first().primaryText)
        assertEquals("Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.", parallel.first().secondaryText)

        // 동일 언어 내 복수 역본 병렬 비교 (개역개정 + 새번역)
        val sameLangParallel = repo.getParallelChapter(
            primaryTranslationId = "ko_krv",
            secondaryTranslationId = "ko_rnksv",
            bookId = 1,
            chapter = 1,
        )
        assertEquals(5, sameLangParallel.size)
        assertEquals("태초에 하나님이 천지를 창조하시니라", sameLangParallel.first().primaryText)
        assertEquals("태초에 하나님이 천지를 창조하셨다.", sameLangParallel.first().secondaryText)
    }

    @Test
    fun visualMediaAndRecursiveMorphemeDictionaryWork() = runBlocking {
        val db = createContentDb()
        SampleContentSeeder.seedIfNeeded(db)
        val repo = SqlDelightContentRepository(db)

        val media = repo.getChapterMediaAttachments(bookId = 2, chapter = 25)
        assertEquals(1, media.size)
        assertEquals("MODEL_3D", media.first().mediaType)
        assertTrue(media.first().dimensionsMetaJson?.contains("cubit") == true)

        val dict = repo.lookupDictionaryWord(
            sourceLang = "mn",
            targetLang = "ko",
            word = "хэлбэржээгүй",
        )
        assertNotNull(dict)
        assertEquals("헤쓰베르줴뀌", dict.reading)
        assertEquals(listOf("хэлбэр", "-жээгүй"), dict.morphemes.map { it.word })
    }

    @Test
    fun userRepositoryComputesHomeSummaryAccurately() = runBlocking {
        val db = createUserDb()
        val q = db.userSchemaQueries
        q.upsertReadingPlan(
            id = "plan_year",
            title = "1년 1독",
            preset_key = "year_1",
            start_date = "2026-01-01",
            end_date = "2026-12-31",
            daily_chapters = 4L,
            alarm_enabled = 1L,
            alarm_time = "07:00",
            is_active = 1L,
            created_at = 100L,
        )
        q.upsertReadingProgress("plan_year", 1L, 1L, 200L)
        q.upsertReadingProgress("plan_year", 1L, 2L, 300L)
        q.upsertSermon(
            id = "sermon_1",
            title = "광야의 인도하심",
            speaker = "담임목사님",
            worship_type = "SUNDAY",
            source_lang = "ko",
            audio_path = "/local/sermon_1.m4a",
            duration_ms = 120000L,
            recorded_at = 400L,
            transcript_text = null,
            ai_summary_json = null,
            application_note = null,
            prayer_request = null,
            updated_at = 400L,
        )
        q.upsertMemo("memo_1", 1L, 1L, 1L, 1L, "태초의 창조 묵상", 500L, 500L)

        val repo = SqlDelightUserRepository(db)
        repo.toggleBookmark(1, 1, 1, enabled = true, timestampMs = 500L)

        val plan = repo.getActiveReadingPlanSummary()
        assertNotNull(plan)
        assertEquals(2, plan.completedChapters)
        assertEquals(1189, plan.targetChapters)

        val sermon = repo.getLatestSermonSummary()
        assertNotNull(sermon)
        assertEquals("광야의 인도하심", sermon.title)

        val counts = repo.getHomeShortcutCounts()
        assertEquals(1, counts.bookmarkCount)
        assertEquals(1, counts.memoCount)

        repo.setHighlight(1, 1, 2, colorKey = "yellow", timestampMs = 600L)
        repo.setHighlight(1, 1, 3, colorKey = "mint", timestampMs = 610L)
        assertEquals(mapOf(2 to "yellow", 3 to "mint"), repo.getHighlightedVerses(1, 1))
        repo.setHighlight(1, 1, 2, colorKey = null, timestampMs = 620L)
        assertEquals(mapOf(3 to "mint"), repo.getHighlightedVerses(1, 1))
        assertEquals(setOf(1), repo.getBookmarkedVerses(1, 1))
        assertEquals(1, repo.getChapterMemos(1, 1).size)
    }

    @Test
    fun searchAndBookIntroductionWorkAcrossLanguages() = runBlocking {
        val db = createContentDb()
        SampleContentSeeder.seedIfNeeded(db)
        val repo = SqlDelightContentRepository(db)

        val koSearch = repo.searchVerses("ko_krv", "규빗")
        assertEquals(1, koSearch.size)
        assertEquals(2, koSearch.first().bookId)
        assertEquals(25, koSearch.first().chapter)

        val enSearch = repo.searchVerses("en_web", "light")
        assertTrue(enSearch.isNotEmpty())

        val koIntro = repo.getBookIntroduction(21, "ko")
        assertNotNull(koIntro)
        assertEquals("전도서 이해하기", koIntro.title)
        assertEquals(1, koIntro.sections.size)

        val mnIntro = repo.getBookIntroduction(21, "mn")
        assertNotNull(mnIntro)
        assertEquals("Номлогчийн үгсийг ойлгох", mnIntro.title)
    }
}
