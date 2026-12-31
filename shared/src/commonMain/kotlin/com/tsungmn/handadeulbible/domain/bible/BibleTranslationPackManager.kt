package com.tsungmn.handadeulbible.domain.bible

import com.tsungmn.handadeulbible.core.network.NetworkConnectionType
import com.tsungmn.handadeulbible.core.network.PlatformPackFetcher
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import com.tsungmn.handadeulbible.domain.repository.LanguagePackLoader
import kotlin.time.Clock

enum class PackInstallPhase {
    Downloading,
    Parsing,
    Saving,
}

/**
 * 온디맨드 성경 역본 팩 다운로드 · 파싱 · DB 설치/삭제 관리자.
 */
class BibleTranslationPackManager(
    private val contentRepository: ContentRepository,
    private val fetcher: PlatformPackFetcher,
) : LanguagePackLoader {

    fun currentNetworkType(): NetworkConnectionType = fetcher.currentNetworkType()

    override suspend fun isPackInstalled(translationId: String): Boolean {
        return contentRepository.getTranslations()
            .firstOrNull { it.id == translationId }
            ?.isInstalled == true
    }

    override suspend fun installPack(translationId: String): Result<Unit> {
        return downloadAndInstall(
            translationId = translationId,
            nowEpochMs = Clock.System.now().toEpochMilliseconds(),
        ).map { }
    }

    suspend fun downloadAndInstall(
        translationId: String,
        nowEpochMs: Long,
        onPhaseChanged: (PackInstallPhase) -> Unit = {},
    ): Result<Int> {
        val descriptor = BiblePackCatalog.find(translationId)
            ?: return Result.failure(IllegalArgumentException("다운로드 가능한 역본이 아닙니다: $translationId"))

        onPhaseChanged(PackInstallPhase.Downloading)
        var rawJson: String? = null
        var lastError: Throwable? = null
        for (url in descriptor.urls) {
            val result = fetcher.fetchText(url)
            if (result.isSuccess) {
                val body = result.getOrNull()
                if (!body.isNullOrBlank()) {
                    rawJson = body
                    break
                }
            } else {
                lastError = result.exceptionOrNull()
            }
        }
        val payload = rawJson
            ?: return Result.failure(lastError ?: IllegalStateException("역본 파일을 받지 못했습니다."))

        onPhaseChanged(PackInstallPhase.Parsing)
        val verses = runCatching { BiblePackParser.parse(payload) }
            .getOrElse { return Result.failure(it) }

        if (verses.size < MIN_VALID_VERSE_COUNT) {
            return Result.failure(
                IllegalStateException("역본 데이터가 올바르지 않습니다 (${verses.size}절)."),
            )
        }

        onPhaseChanged(PackInstallPhase.Saving)
        return runCatching {
            contentRepository.installTranslationPack(
                translationId = translationId,
                verses = verses,
                downloadedAtEpochMs = nowEpochMs,
            )
            verses.size
        }
    }

    suspend fun uninstall(translationId: String): Result<Unit> {
        val translation = contentRepository.getTranslations()
            .firstOrNull { it.id == translationId }
            ?: return Result.failure(IllegalArgumentException("역본 정보를 찾을 수 없습니다: $translationId"))
        if (translation.isBundled) {
            return Result.failure(IllegalStateException("기본 내장 역본은 삭제할 수 없습니다."))
        }
        return runCatching {
            contentRepository.uninstallTranslationPack(translationId)
        }
    }

    private companion object {
        const val MIN_VALID_VERSE_COUNT = 1_000
    }
}
