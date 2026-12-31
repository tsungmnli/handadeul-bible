package com.tsungmn.handadeulbible.data.repository

import com.tsungmn.handadeulbible.db.content.ContentDatabase
import com.tsungmn.handadeulbible.domain.bible.BiblePackCatalog
import com.tsungmn.handadeulbible.domain.model.AppendixEntry
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BibleVerseInsert
import com.tsungmn.handadeulbible.domain.model.BookIntroSection
import com.tsungmn.handadeulbible.domain.model.BookIntroduction
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.domain.model.DictionaryEntryDetail
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.domain.model.MorphemePart
import com.tsungmn.handadeulbible.domain.model.ParallelVerse
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.VisualMediaAttachment
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class SqlDelightContentRepository(
    private val database: ContentDatabase,
) : ContentRepository {

    private val q get() = database.contentSchemaQueries

    override suspend fun getLanguages(): List<LanguageInfo> =
        q.selectAllLanguages().executeAsList().map { row ->
            LanguageInfo(
                code = row.code,
                nativeName = row.native_name,
                scriptType = row.script_type,
                sortStrategy = row.sort_strategy,
                isRtl = row.is_rtl != 0L,
                defaultFontKey = row.default_font_key,
            )
        }.sortedWith(
            compareBy(
                { PREFERRED_LANGUAGE_ORDER.indexOf(it.code).let { idx -> if (idx >= 0) idx else Int.MAX_VALUE } },
                { it.code },
            ),
        )

    override suspend fun getTranslations(languageCode: String?): List<TranslationInfo> {
        val rows = if (languageCode == null) {
            q.selectAllTranslations().executeAsList().map { row ->
                val descriptor = BiblePackCatalog.find(row.id)
                TranslationInfo(
                    id = row.id,
                    languageCode = row.language_code,
                    name = row.name,
                    abbreviation = row.abbreviation,
                    isBundled = row.is_bundled != 0L,
                    packVersion = row.pack_version.toInt(),
                    downloadedAt = row.downloaded_at,
                    isDownloadable = descriptor != null,
                    estimatedSizeMb = descriptor?.estimatedSizeMb,
                )
            }
        } else {
            q.selectTranslationsByLanguage(languageCode).executeAsList().map { row ->
                val descriptor = BiblePackCatalog.find(row.id)
                TranslationInfo(
                    id = row.id,
                    languageCode = row.language_code,
                    name = row.name,
                    abbreviation = row.abbreviation,
                    isBundled = row.is_bundled != 0L,
                    packVersion = row.pack_version.toInt(),
                    downloadedAt = row.downloaded_at,
                    isDownloadable = descriptor != null,
                    estimatedSizeMb = descriptor?.estimatedSizeMb,
                )
            }
        }
        return rows
    }

    override suspend fun getLocalizedBooks(languageCode: String): List<BibleBookInfo> =
        q.selectLocalizedBooks(languageCode).executeAsList().map { row ->
            BibleBookInfo(
                bookId = row.book_id.toInt(),
                testament = row.testament,
                chapterCount = row.chapter_count.toInt(),
                languageCode = row.language_code,
                fullName = row.full_name,
                shortName = row.short_name,
                sortGroup = row.sort_group,
            )
        }

    override suspend fun getVerse(
        translationId: String,
        bookId: Int,
        chapter: Int,
        verse: Int,
    ): DailyVerse? = q.selectVerse(
        translation_id = translationId,
        book_id = bookId.toLong(),
        chapter = chapter.toLong(),
        verse = verse.toLong(),
    ).executeAsOneOrNull()?.let { row ->
        DailyVerse(
            translationId = row.translation_id,
            languageCode = row.language_code,
            bookId = row.book_id.toInt(),
            bookName = row.full_name,
            shortBookName = row.short_name,
            chapter = row.chapter.toInt(),
            verse = row.verse.toInt(),
            text = row.text,
        )
    }

    override suspend fun getParallelChapter(
        primaryTranslationId: String,
        secondaryTranslationId: String?,
        bookId: Int,
        chapter: Int,
    ): List<ParallelVerse> = q.selectParallelChapterVerses(
        secondaryTranslationId = secondaryTranslationId ?: "",
        primaryTranslationId = primaryTranslationId,
        bookId = bookId.toLong(),
        chapter = chapter.toLong(),
    ).executeAsList().map { row ->
        ParallelVerse(
            bookId = row.book_id.toInt(),
            chapter = row.chapter.toInt(),
            verse = row.verse.toInt(),
            primaryText = row.primary_text,
            secondaryText = row.secondary_text,
        )
    }

    override suspend fun getChapterMediaAttachments(
        bookId: Int,
        chapter: Int,
    ): List<VisualMediaAttachment> = q.selectChapterMediaAttachments(
        book_id = bookId.toLong(),
        chapter = chapter.toLong(),
    ).executeAsList().map { row ->
        VisualMediaAttachment(
            id = row.id,
            bookId = row.book_id.toInt(),
            chapter = row.chapter.toInt(),
            verseStart = row.verse_start.toInt(),
            verseEnd = row.verse_end.toInt(),
            mediaType = row.media_type,
            titleI18nJson = row.title_i18n_json,
            descriptionI18nJson = row.description_i18n_json,
            assetUrl = row.asset_url,
            dimensionsMetaJson = row.dimensions_meta_json,
        )
    }

    override suspend fun lookupDictionaryWord(
        sourceLang: String,
        targetLang: String,
        word: String,
    ): DictionaryEntryDetail? {
        val entry = q.selectDictionaryEntryByWord(
            source_lang = sourceLang,
            target_lang = targetLang,
            word = word,
        ).executeAsOneOrNull() ?: return null

        val morphemes = q.selectMorphemesForEntry(entry.id).executeAsList().map { row ->
            MorphemePart(
                position = row.position.toInt(),
                role = row.morpheme_role,
                word = row.word,
                reading = row.reading,
                meaning = row.meaning,
            )
        }

        return DictionaryEntryDetail(
            id = entry.id,
            sourceLang = entry.source_lang,
            targetLang = entry.target_lang,
            word = entry.word,
            reading = entry.reading,
            meaning = entry.meaning,
            originType = entry.origin_type,
            morphemes = morphemes,
        )
    }

    override suspend fun searchVerses(
        translationId: String,
        query: String,
    ): List<DailyVerse> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return q.searchVersesByText(
            translation_id = translationId,
            value_ = trimmed,
        ).executeAsList().map { row ->
            DailyVerse(
                translationId = row.translation_id,
                languageCode = row.language_code,
                bookId = row.book_id.toInt(),
                bookName = row.full_name,
                shortBookName = row.short_name,
                chapter = row.chapter.toInt(),
                verse = row.verse.toInt(),
                text = row.text,
            )
        }
    }

    override suspend fun getAvailableChapters(
        translationId: String,
        bookId: Int,
    ): List<Int> = q.selectAvailableChaptersForBook(
        translation_id = translationId,
        book_id = bookId.toLong(),
    ).executeAsList().map { it.toInt() }

    override suspend fun getVerseNumbers(
        translationId: String,
        bookId: Int,
        chapter: Int,
    ): List<Int> = q.selectVerseNumbersForChapter(
        translation_id = translationId,
        book_id = bookId.toLong(),
        chapter = chapter.toLong(),
    ).executeAsList().map { it.toInt() }

    override suspend fun getBookIntroduction(
        bookId: Int,
        languageCode: String,
    ): BookIntroduction? {
        val row = q.selectBookIntroduction(
            book_id = bookId.toLong(),
            language_code = languageCode,
        ).executeAsOneOrNull() ?: return null

        val sections = runCatching {
            json.decodeFromString<List<RawIntroSection>>(row.sections_json)
                .map { BookIntroSection(heading = it.heading, paragraphs = it.paragraphs) }
        }.getOrDefault(emptyList())

        return BookIntroduction(
            bookId = row.book_id.toInt(),
            languageCode = row.language_code,
            title = row.title,
            sections = sections,
        )
    }

    override suspend fun getAppendixEntries(languageCode: String): List<AppendixEntry> =
        q.selectAppendixByLanguage(languageCode).executeAsList().map { row ->
            AppendixEntry(
                slug = row.slug,
                languageCode = row.language_code,
                category = row.category,
                title = row.title,
                body = row.body,
                sortOrder = row.sort_order.toInt(),
            )
        }

    override suspend fun getHymns(languageCode: String): List<HymnItem> =
        q.selectHymnsByLanguage(languageCode).executeAsList().map { row ->
            HymnItem(
                id = row.id,
                number = row.number.toInt(),
                languageCode = row.language_code,
                title = row.title,
                referenceVerse = row.reference_verse,
                lyrics = row.lyrics.orEmpty(),
                isPublicDomain = row.is_public_domain != 0L,
                melodyUrl = row.melody_url,
                vocalUrl = row.vocal_url,
            )
        }

    override suspend fun getHymnById(id: String): HymnItem? =
        q.selectHymnById(id).executeAsOneOrNull()?.let { row ->
            HymnItem(
                id = row.id,
                number = row.number.toInt(),
                languageCode = row.language_code,
                title = row.title,
                referenceVerse = row.reference_verse,
                lyrics = row.lyrics.orEmpty(),
                isPublicDomain = row.is_public_domain != 0L,
                melodyUrl = row.melody_url,
                vocalUrl = row.vocal_url,
            )
        }

    override suspend fun importHymnPack(hymns: List<HymnItem>) {
        if (hymns.isEmpty()) return
        database.transaction {
            hymns.forEach { hymn ->
                q.upsertHymn(
                    id = hymn.id,
                    number = hymn.number.toLong(),
                    language_code = hymn.languageCode,
                    title = hymn.title,
                    reference_verse = hymn.referenceVerse,
                    lyrics = hymn.lyrics,
                    is_public_domain = if (hymn.isPublicDomain) 1L else 0L,
                    melody_url = hymn.melodyUrl,
                    vocal_url = hymn.vocalUrl,
                )
            }
        }
    }

    override suspend fun installTranslationPack(
        translationId: String,
        verses: List<BibleVerseInsert>,
        downloadedAtEpochMs: Long,
    ) {
        database.transaction {
            q.deleteVersesByTranslation(translationId)
            verses.forEach { verse ->
                q.upsertVerse(
                    translation_id = translationId,
                    book_id = verse.bookId.toLong(),
                    chapter = verse.chapter.toLong(),
                    verse = verse.verse.toLong(),
                    text = verse.text,
                )
            }
            q.markTranslationDownloaded(
                downloaded_at = downloadedAtEpochMs,
                id = translationId,
            )
        }
    }

    override suspend fun uninstallTranslationPack(translationId: String) {
        database.transaction {
            q.deleteVersesByTranslation(translationId)
            q.clearTranslationDownload(translationId)
        }
    }

    override suspend fun getVerseCount(translationId: String): Int =
        q.selectVerseCountByTranslation(translationId).executeAsOne().toInt()

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
        val PREFERRED_LANGUAGE_ORDER = listOf("ko", "en", "ja", "zh-Hant", "zh-Hans", "mn")
    }
}

@Serializable
private data class RawIntroSection(
    val heading: String,
    val paragraphs: List<String> = emptyList(),
)
