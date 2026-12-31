package com.tsungmn.handadeulbible.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.tsungmn.handadeulbible.data.repository.SqlDelightContentRepository
import com.tsungmn.handadeulbible.data.repository.SqlDelightUserRepository
import com.tsungmn.handadeulbible.db.content.ContentDatabase
import com.tsungmn.handadeulbible.db.user.UserDatabase
import com.tsungmn.handadeulbible.domain.loadCustomWorshipTypes
import com.tsungmn.handadeulbible.domain.model.BibleWindowTab
import com.tsungmn.handadeulbible.domain.model.ReadingPlanRecord
import com.tsungmn.handadeulbible.domain.model.SermonPassageRef
import com.tsungmn.handadeulbible.domain.model.SermonRecordingItem
import com.tsungmn.handadeulbible.domain.model.SermonTimestampItem
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.saveCustomWorshipTypes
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
    fun seederIsIdempotentAndLoadsSixLanguages(): Unit = runBlocking {
        val db = createContentDb()
        SampleContentSeeder.seedIfNeeded(db)
        SampleContentSeeder.seedIfNeeded(db)

        val repo = SqlDelightContentRepository(db)
        val languages = repo.getLanguages()
        assertEquals(listOf("ko", "en", "ja", "zh-Hant", "zh-Hans", "mn"), languages.map { it.code })
        assertEquals("繁體中文", languages.first { it.code == "zh-Hant" }.nativeName)

        val translations = repo.getTranslations()
        assertEquals(12, translations.size)
        assertEquals(3, translations.count { it.languageCode == "ko" })
        assertEquals(3, translations.count { it.languageCode == "en" })
        assertEquals(1, translations.count { it.languageCode == "ja" })
        assertEquals(2, translations.count { it.languageCode == "zh-Hans" })
        assertEquals(1, translations.count { it.languageCode == "zh-Hant" })
        assertEquals(2, translations.count { it.languageCode == "mn" })
        val koBooks = repo.getLocalizedBooks("ko")
        assertEquals(66, koBooks.size)
        assertEquals(39, koBooks.count { it.testament == "OT" })
        assertEquals(27, koBooks.count { it.testament == "NT" })
        assertEquals(150, koBooks.first { it.bookId == 19 }.chapterCount)
        assertEquals(66, repo.getLocalizedBooks("en").size)
        assertEquals(66, repo.getLocalizedBooks("ja").size)
        assertEquals(66, repo.getLocalizedBooks("zh-Hans").size)
        assertEquals(66, repo.getLocalizedBooks("zh-Hant").size)
        assertEquals(66, repo.getLocalizedBooks("mn").size)
        assertEquals("創世記", repo.getLocalizedBooks("ja").first().fullName)
        assertEquals("創世記", repo.getLocalizedBooks("zh-Hant").first().fullName)
        assertEquals("Эхлэл", repo.getLocalizedBooks("mn").first().fullName)
        assertNotNull(repo.getVerse("ja_kougo", bookId = 1, chapter = 1, verse = 1))
        assertNotNull(repo.getVerse("ja_kougo", bookId = 20, chapter = 16, verse = 9))
        assertNotNull(repo.getVerse("zh_cuv_t", bookId = 1, chapter = 1, verse = 1))
        assertNotNull(repo.getVerse("zh_cuv_t", bookId = 20, chapter = 16, verse = 9))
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
        q.upsertMemo("memo_1", 1L, 1L, 1L, 1L, "태초의 창조 묵상", null, 500L, 500L)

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
    fun schemaVersion2SupportsRichMemosOverlappingLookupAndWindows() = runBlocking {
        assertEquals(3L, UserDatabase.Schema.version)
        val db = createUserDb()
        val repo = SqlDelightUserRepository(db)

        val drawingJson = """{"version":1,"aspectRatio":1.4,"strokes":[{"tool":"PEN","colorKey":"ink","widthRatio":0.007,"points":[{"x":0.1,"y":0.2}]}]}"""
        repo.saveMemo(
            id = "memo_group",
            bookId = 1,
            chapter = 1,
            verseStart = 1,
            verseEnd = 3,
            content = "창조 묵상 그룹",
            drawingStrokesJson = drawingJson,
            timestampMs = 100L,
        )
        repo.saveMemo(
            id = "memo_other",
            bookId = 1,
            chapter = 1,
            verseStart = 5,
            verseEnd = 5,
            content = "빛과 어둠",
            drawingStrokesJson = null,
            timestampMs = 110L,
        )

        val overlapping = repo.getOverlappingMemos(bookId = 1, chapter = 1, verseStart = 2, verseEnd = 2)
        assertEquals(1, overlapping.size)
        assertEquals("memo_group", overlapping.first().id)
        assertEquals(drawingJson, overlapping.first().drawingStrokesJson)

        repo.deleteMemo("memo_other")
        assertEquals(1, repo.getChapterMemos(1, 1).size)

        val w1 = BibleWindowTab("w1", null, 1, 1, "ko_krv", "mn_mbs", 0, true, 200L)
        val w2 = BibleWindowTab("w2", "주일예배", 2, 25, "ko_krv", null, 1, false, 210L)
        repo.saveBibleWindow(w1)
        repo.saveBibleWindow(w2)
        assertEquals(listOf("w1", "w2"), repo.getBibleWindows().map { it.id })

        repo.setActiveBibleWindow("w2", updatedAt = 220L)
        val afterSwitch = repo.getBibleWindows()
        assertEquals(false, afterSwitch.first { it.id == "w1" }.isActive)
        assertEquals(true, afterSwitch.first { it.id == "w2" }.isActive)

        repo.deleteBibleWindow("w2")
        assertEquals(1, repo.getBibleWindows().size)
    }

    @Test
    fun userDatabaseMigratesFromV1ToV2PreservingExistingMemos() = runBlocking {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(
            identifier = null,
            sql = """
                CREATE TABLE verse_memos (
                    id TEXT NOT NULL PRIMARY KEY,
                    book_id INTEGER NOT NULL,
                    chapter INTEGER NOT NULL,
                    verse_start INTEGER NOT NULL,
                    verse_end INTEGER NOT NULL,
                    content TEXT NOT NULL,
                    created_at INTEGER NOT NULL,
                    updated_at INTEGER NOT NULL
                );
            """.trimIndent(),
            parameters = 0,
        )
        driver.execute(
            identifier = null,
            sql = "INSERT INTO verse_memos(id, book_id, chapter, verse_start, verse_end, content, created_at, updated_at) VALUES ('v1_memo', 1, 1, 1, 2, '기존 메모', 100, 100);",
            parameters = 0,
        )

        UserDatabase.Schema.migrate(driver, oldVersion = 1L, newVersion = 2L)
        val db = UserDatabase(driver)
        val repo = SqlDelightUserRepository(db)

        val migrated = repo.getChapterMemos(1, 1)
        assertEquals(1, migrated.size)
        assertEquals("기존 메모", migrated.first().content)
        assertEquals(null, migrated.first().drawingStrokesJson)

        repo.saveBibleWindow(BibleWindowTab("w_after", null, 1, 1, "ko_krv", null, 0, true, 200L))
        assertEquals(1, repo.getBibleWindows().size)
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

    @Test
    fun sermonCrudPassagesTimestampsAndChapterLinksWork() = runBlocking {
        val db = createUserDb()
        val repo = SqlDelightUserRepository(db)

        val sermon = SermonRecordingItem(
            id = "sermon_p4",
            title = "창조와 안식",
            speaker = "김목사님",
            worshipType = WorshipType.SUNDAY,
            sourceLang = "ko",
            audioPath = "/local/sermon_p4.m4a",
            durationMs = 240_000L,
            recordedAt = 1000L,
            transcriptText = "오늘 본문은 창세기 1장 1절에서 5절입니다.",
            aiSummaryJson = """{"version":1,"sourceLanguageCode":"ko","oneLineSummary":"창조의 빛과 안식"}""",
            applicationNote = "하루의 첫 시간을 말씀으로 열기",
            prayerRequest = "선교지 교회를 위해",
            updatedAt = 1000L,
        )
        repo.saveSermon(sermon)

        val customTypes = listOf(WorshipType.custom("수요예배"), WorshipType.custom("청년예배"))
        repo.saveCustomWorshipTypes(customTypes, updatedAtEpochMs = 1010L)
        assertEquals(listOf("수요예배", "청년예배"), repo.loadCustomWorshipTypes().map { it.label })

        val afterSingleRemoval = customTypes.filterNot { it.label == "수요예배" }
        repo.saveCustomWorshipTypes(afterSingleRemoval, updatedAtEpochMs = 1020L)
        assertEquals(listOf("청년예배"), repo.loadCustomWorshipTypes().map { it.label })

        repo.saveCustomWorshipTypes(emptyList(), updatedAtEpochMs = 1030L)
        assertTrue(repo.loadCustomWorshipTypes().isEmpty())

        val all = repo.getAllSermons()
        assertEquals(1, all.size)
        assertEquals("창조와 안식", all.first().title)
        assertEquals(listOf("김목사님"), repo.getRecentSpeakers())

        repo.addSermonPassage(
            SermonPassageRef(
                id = "sp_1",
                sermonId = "sermon_p4",
                bookId = 1,
                chapter = 1,
                verseStart = 29,
                verseEnd = 1,
                chapterEnd = 2,
            ),
        )
        val ch1Links = repo.getSermonsForChapter(1, 1)
        val ch2Links = repo.getSermonsForChapter(1, 2)
        assertEquals(1, ch1Links.size)
        assertEquals(1, ch2Links.size)
        assertEquals("창조와 안식", ch1Links.first().title)
        assertEquals(240_000L, ch1Links.first().durationMs)
        assertEquals(1, ch1Links.first().chapterStart)
        assertEquals(2, ch1Links.first().chapterEnd)
        assertEquals(29, ch1Links.first().verseStart)
        assertEquals(1, ch1Links.first().verseEnd)
        assertEquals(29, ch1Links.first().anchorVerseIn(1))
        assertEquals(1, ch2Links.first().anchorVerseIn(2))
        assertEquals("1:29~2:1", ch1Links.first().rangeLabel(1))
        assertEquals(1L, db.userSchemaQueries.countSermonsForChapter(bookId = 1L, chapter = 2L).executeAsOne())

        repo.saveSermonTimestamp(
            SermonTimestampItem(
                id = "ts_1",
                sermonId = "sermon_p4",
                offsetMs = 65_000L,
                label = "01:05",
                note = "핵심 적용 포인트",
                isBookmarked = true,
                createdAt = 1050L,
            ),
        )
        val detail = repo.getSermonDetail("sermon_p4")
        assertNotNull(detail)
        assertEquals(1, detail.passages.size)
        assertEquals(1, detail.passages.first().chapter)
        assertEquals(2, detail.passages.first().chapterEnd)
        assertEquals(29, detail.passages.first().verseStart)
        assertEquals(1, detail.passages.first().verseEnd)
        assertEquals(1, detail.timestamps.size)
        assertEquals("01:05", detail.timestamps.first().label)

        repo.deleteSermon("sermon_p4")
        assertTrue(repo.getAllSermons().isEmpty())
        assertTrue(repo.getSermonsForChapter(1, 1).isEmpty())
    }

    @Test
    fun userDatabaseMigratesFromV2ToV3AddingChapterEnd() = runBlocking {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(
            identifier = null,
            sql = """
                CREATE TABLE sermon_recordings (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT,
                    speaker TEXT,
                    worship_type TEXT NOT NULL DEFAULT 'SUNDAY',
                    source_lang TEXT NOT NULL DEFAULT 'ko',
                    audio_path TEXT NOT NULL,
                    duration_ms INTEGER NOT NULL DEFAULT 0,
                    recorded_at INTEGER NOT NULL,
                    transcript_text TEXT,
                    ai_summary_json TEXT,
                    application_note TEXT,
                    prayer_request TEXT,
                    updated_at INTEGER NOT NULL
                );
            """.trimIndent(),
            parameters = 0,
        )
        driver.execute(
            identifier = null,
            sql = """
                CREATE TABLE sermon_passages (
                    id TEXT NOT NULL PRIMARY KEY,
                    sermon_id TEXT NOT NULL REFERENCES sermon_recordings(id) ON DELETE CASCADE,
                    book_id INTEGER NOT NULL,
                    chapter INTEGER NOT NULL,
                    verse_start INTEGER,
                    verse_end INTEGER
                );
            """.trimIndent(),
            parameters = 0,
        )
        driver.execute(
            identifier = null,
            sql = "INSERT INTO sermon_recordings(id, title, audio_path, recorded_at, updated_at) VALUES ('s_v2', '기존 설교', '/a.m4a', 100, 100);",
            parameters = 0,
        )
        driver.execute(
            identifier = null,
            sql = "INSERT INTO sermon_passages(id, sermon_id, book_id, chapter, verse_start, verse_end) VALUES ('p_v2', 's_v2', 1, 1, 1, 5);",
            parameters = 0,
        )

        UserDatabase.Schema.migrate(driver, oldVersion = 2L, newVersion = 3L)
        val db = UserDatabase(driver)
        val links = db.userSchemaQueries.selectSermonsForChapter(bookId = 1L, chapter = 1L).executeAsList()
        assertEquals(1, links.size)
        assertEquals("기존 설교", links.first().title)
    }

    @Test
    fun readingPlanCrudProgressAlarmAndCascadeDeleteWork() = runBlocking {
        val db = createUserDb()
        val repo = SqlDelightUserRepository(db)

        val plan = ReadingPlanRecord(
            id = "plan_custom_1",
            title = "룻기 4일 통독",
            presetKey = "custom",
            bookIds = listOf(8),
            startDate = "2026-01-01",
            endDate = "2026-01-04",
            dailyChapters = 1,
            alarmEnabled = false,
            alarmTime = null,
            isActive = true,
            createdAt = 100L,
        )
        repo.createReadingPlan(plan)

        val summary = repo.getActiveReadingPlanSummary()
        assertNotNull(summary)
        assertEquals(4, summary.targetChapters)
        assertEquals(0, summary.completedChapters)

        repo.setReadingChapterCompleted("plan_custom_1", bookId = 8, chapter = 1, completed = true, timestampMs = 200L)
        assertEquals(1, repo.getActiveReadingPlanSummary()?.completedChapters)

        repo.updateReadingPlanAlarm("plan_custom_1", enabled = true, alarmTime = "07:30")
        val reloaded = repo.getActiveReadingPlan()
        assertNotNull(reloaded)
        assertEquals(true, reloaded.alarmEnabled)
        assertEquals("07:30", reloaded.alarmTime)
        assertEquals(1, reloaded.completed.size)

        repo.setReadingChapterCompleted("plan_custom_1", bookId = 8, chapter = 1, completed = false, timestampMs = 210L)
        assertEquals(0, repo.getActiveReadingPlan()?.completed?.size)

        repo.deleteReadingPlan("plan_custom_1")
        assertTrue(repo.getAllReadingPlans().isEmpty())
    }

    @Test
    fun appendixEntriesExistInAllFourLanguages() = runBlocking {
        val db = createContentDb()
        SampleContentSeeder.seedIfNeeded(db)
        val repo = SqlDelightContentRepository(db)

        val expectedSlugs = listOf("apostles_creed", "lords_prayer", "ten_commandments", "responsive_reading")
        listOf("ko", "en", "ja", "zh-Hans", "zh-Hant", "mn").forEach { lang ->
            val entries = repo.getAppendixEntries(lang)
            assertEquals(expectedSlugs, entries.map { it.slug })
        }
    }

    @Test
    fun userBackupExportWipeAndRestoreRoundTripPreservesAllTables() = runBlocking {
        val db = createUserDb()
        val repo = SqlDelightUserRepository(db)

        repo.setPreference("theme_mode", "DARK", 10L)
        repo.toggleBookmark(1, 1, 1, enabled = true, timestampMs = 20L)
        repo.setHighlight(1, 1, 2, colorKey = "mint", timestampMs = 30L)
        repo.saveMemo("m_rt", 1, 1, 1, 3, "왕복 백업 메모", """{"version":1}""", 40L)
        repo.saveBibleWindow(BibleWindowTab("w_rt", "주일", 1, 1, "ko_krv", "mn_mbs", 0, true, 50L))
        repo.createReadingPlan(
            ReadingPlanRecord(
                id = "rp_rt",
                title = "룻기 통독",
                presetKey = "custom",
                bookIds = listOf(8),
                startDate = "2026-01-01",
                endDate = "2026-01-04",
                dailyChapters = 1,
                alarmEnabled = true,
                alarmTime = "07:00",
                isActive = true,
                createdAt = 60L,
            ),
        )
        repo.setReadingChapterCompleted("rp_rt", 8, 1, completed = true, timestampMs = 70L)
        repo.saveSermon(
            SermonRecordingItem(
                id = "s_rt",
                title = "백업 설교",
                speaker = "박목사님",
                worshipType = WorshipType.SUNDAY,
                audioPath = "/a.m4a",
                durationMs = 120_000L,
                recordedAt = 80L,
                prayerRequest = "감사 기도",
            ),
        )
        repo.addSermonPassage(SermonPassageRef("p_rt", "s_rt", 1, 1, 29, 1, chapterEnd = 2))
        repo.saveSermonTimestamp(SermonTimestampItem("t_rt", "s_rt", 30_000L, "00:30", "서론", true, 90L))

        val exported = repo.exportUserBackupSnapshot(exportedAtEpochMs = 100L)
        val jsonText = com.tsungmn.handadeulbible.domain.backup.HandadeulBackupCodec.encodeJson(exported)

        val freshDb = createUserDb()
        val freshRepo = SqlDelightUserRepository(freshDb)
        val decoded = com.tsungmn.handadeulbible.domain.backup.HandadeulBackupCodec.decodeJson(jsonText).getOrThrow()
        freshRepo.restoreUserBackupSnapshot(decoded)

        assertEquals("DARK", freshRepo.getPreference("theme_mode"))
        assertEquals(setOf(1), freshRepo.getBookmarkedVerses(1, 1))
        assertEquals(mapOf(2 to "mint"), freshRepo.getHighlightedVerses(1, 1))
        assertEquals("왕복 백업 메모", freshRepo.getChapterMemos(1, 1).first().content)
        assertEquals("""{"version":1}""", freshRepo.getChapterMemos(1, 1).first().drawingStrokesJson)
        assertEquals(1, freshRepo.getBibleWindows().size)
        assertEquals(1, freshRepo.getActiveReadingPlan()?.completed?.size)
        val restoredSermon = freshRepo.getSermonDetail("s_rt")
        assertNotNull(restoredSermon)
        assertEquals("감사 기도", restoredSermon.sermon.prayerRequest)
        assertEquals(2, restoredSermon.passages.first().chapterEnd)
        assertEquals(1, restoredSermon.timestamps.size)
    }

    @Test
    fun installAndUninstallTranslationPackRoundTrip() = runBlocking {
        val db = createContentDb()
        SampleContentSeeder.seedIfNeeded(db)
        val repo = SqlDelightContentRepository(db)

        val verses = listOf(
            com.tsungmn.handadeulbible.domain.model.BibleVerseInsert(1, 1, 1, "In the beginning God created the heavens and the earth."),
            com.tsungmn.handadeulbible.domain.model.BibleVerseInsert(1, 1, 2, "And the earth was waste and void."),
        )
        repo.installTranslationPack("en_asv", verses, downloadedAtEpochMs = 123456L)

        val installed = repo.getTranslations().first { it.id == "en_asv" }
        assertTrue(installed.isInstalled)
        assertEquals(123456L, installed.downloadedAt)
        assertTrue(installed.isDownloadable)
        assertEquals(2, repo.getVerseCount("en_asv"))

        val parallel = repo.getParallelChapter("ko_krv", "en_asv", bookId = 1, chapter = 1)
        assertEquals("In the beginning God created the heavens and the earth.", parallel.first().secondaryText)

        repo.uninstallTranslationPack("en_asv")
        val afterDelete = repo.getTranslations().first { it.id == "en_asv" }
        assertEquals(false, afterDelete.isInstalled)
        assertEquals(null, afterDelete.downloadedAt)
        assertEquals(0, repo.getVerseCount("en_asv"))
    }

    @Test
    fun seederSkipsFakeSampleVersesWhenBundledContentExists() = runBlocking {
        val db = createContentDb()
        val q = db.contentSchemaQueries
        q.upsertMeta(SampleContentSeeder.META_BUNDLED_CONTENT_VERSION, "2026.12.31-pd2-slim")
        q.upsertLanguage("ko", "한국어", "HANGUL", "CHOSEONG", 0L, "noto_serif_kr")
        q.upsertTranslation("ko_krv_old", "ko", "개역한글", "한글", "Public Domain", 1L, 1L, null)
        q.upsertBook(1L, "OT", 50L)
        q.upsertVerse("ko_krv_old", 1L, 1L, 1L, "태초에 하나님이 천지를 창조하시니라")

        SampleContentSeeder.seedIfNeeded(db)
        val repo = SqlDelightContentRepository(db)

        val translations = repo.getTranslations()
        assertTrue(translations.first { it.id == "ko_krv_old" }.isBundled)
        assertEquals(false, translations.first { it.id == "ko_krv" }.isBundled)
        assertEquals(false, translations.first { it.id == "mn_mbs" }.isBundled)
        assertEquals(1, repo.getVerseCount("ko_krv_old"))
        assertEquals(0, repo.getVerseCount("ko_krv"))
        assertEquals(0, repo.getVerseCount("ko_rnksv"))
        assertEquals(0, repo.getVerseCount("mn_mbs"))
        assertEquals(66, repo.getLocalizedBooks("ko").size)
        assertEquals(66, repo.getLocalizedBooks("mn").size)
        assertTrue(repo.getAppendixEntries("ko").isNotEmpty())
        assertTrue(repo.getHymns("ko").isNotEmpty())
    }
}
