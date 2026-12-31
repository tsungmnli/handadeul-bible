package com.tsungmn.handadeulbible.domain.repository

import com.tsungmn.handadeulbible.domain.model.AppendixEntry
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.BibleVerseInsert
import com.tsungmn.handadeulbible.domain.model.BookIntroduction
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.domain.model.DictionaryEntryDetail
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.domain.model.ParallelVerse
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.VisualMediaAttachment

interface ContentRepository {
    suspend fun getLanguages(): List<LanguageInfo>
    suspend fun getTranslations(languageCode: String? = null): List<TranslationInfo>
    suspend fun getLocalizedBooks(languageCode: String): List<BibleBookInfo>
    suspend fun getVerse(
        translationId: String,
        bookId: Int,
        chapter: Int,
        verse: Int,
    ): DailyVerse?

    suspend fun getParallelChapter(
        primaryTranslationId: String,
        secondaryTranslationId: String?,
        bookId: Int,
        chapter: Int,
    ): List<ParallelVerse>

    suspend fun getChapterMediaAttachments(
        bookId: Int,
        chapter: Int,
    ): List<VisualMediaAttachment>

    suspend fun lookupDictionaryWord(
        sourceLang: String,
        targetLang: String,
        word: String,
    ): DictionaryEntryDetail?

    suspend fun searchVerses(
        translationId: String,
        query: String,
    ): List<DailyVerse>

    suspend fun getAvailableChapters(
        translationId: String,
        bookId: Int,
    ): List<Int>

    suspend fun getVerseNumbers(
        translationId: String,
        bookId: Int,
        chapter: Int,
    ): List<Int>

    suspend fun getBookIntroduction(
        bookId: Int,
        languageCode: String,
    ): BookIntroduction?

    suspend fun getAppendixEntries(
        languageCode: String,
    ): List<AppendixEntry>

    suspend fun getHymns(languageCode: String = "ko"): List<HymnItem>
    suspend fun getHymnById(id: String): HymnItem?
    suspend fun importHymnPack(hymns: List<HymnItem>)

    suspend fun installTranslationPack(
        translationId: String,
        verses: List<BibleVerseInsert>,
        downloadedAtEpochMs: Long,
    )

    suspend fun uninstallTranslationPack(translationId: String)
    suspend fun getVerseCount(translationId: String): Int
}

/**
 * 추후 언어팩(영어, 중국어, 추가 역본 등) 다운로드/설치 확장을 위한 인터페이스
 */
interface LanguagePackLoader {
    suspend fun isPackInstalled(translationId: String): Boolean
    suspend fun installPack(translationId: String): Result<Unit>
}
