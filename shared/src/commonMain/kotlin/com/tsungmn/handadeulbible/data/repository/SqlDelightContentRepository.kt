package com.tsungmn.handadeulbible.data.repository

import com.tsungmn.handadeulbible.db.content.ContentDatabase
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.domain.model.DictionaryEntryDetail
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.domain.model.MorphemePart
import com.tsungmn.handadeulbible.domain.model.ParallelVerse
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.VisualMediaAttachment
import com.tsungmn.handadeulbible.domain.repository.ContentRepository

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
        }

    override suspend fun getTranslations(languageCode: String?): List<TranslationInfo> {
        val rows = if (languageCode == null) {
            q.selectAllTranslations().executeAsList().map { row ->
                TranslationInfo(
                    id = row.id,
                    languageCode = row.language_code,
                    name = row.name,
                    abbreviation = row.abbreviation,
                    isBundled = row.is_bundled != 0L,
                    packVersion = row.pack_version.toInt(),
                )
            }
        } else {
            q.selectTranslationsByLanguage(languageCode).executeAsList().map { row ->
                TranslationInfo(
                    id = row.id,
                    languageCode = row.language_code,
                    name = row.name,
                    abbreviation = row.abbreviation,
                    isBundled = row.is_bundled != 0L,
                    packVersion = row.pack_version.toInt(),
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
}
