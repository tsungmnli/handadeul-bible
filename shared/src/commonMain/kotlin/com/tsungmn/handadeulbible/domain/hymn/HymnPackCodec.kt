package com.tsungmn.handadeulbible.domain.hymn

import com.tsungmn.handadeulbible.domain.model.HymnItem
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class HymnPackEntry(
    val number: Int,
    val title: String,
    val lyrics: String = "",
    val referenceVerse: String? = null,
    val languageCode: String = "ko",
    val isPublicDomain: Boolean = false,
    val melodyUrl: String? = null,
    val vocalUrl: String? = null,
) {
    fun toHymnItem(): HymnItem = HymnItem(
        id = "hymn_${languageCode}_$number",
        number = number,
        languageCode = languageCode,
        title = title.trim(),
        referenceVerse = referenceVerse?.trim()?.takeIf { it.isNotEmpty() },
        lyrics = lyrics.trim(),
        isPublicDomain = isPublicDomain,
        melodyUrl = melodyUrl?.trim()?.takeIf { it.isNotEmpty() },
        vocalUrl = vocalUrl?.trim()?.takeIf { it.isNotEmpty() },
    )
}

@Serializable
data class HymnPackPayload(
    val packName: String = "로컬 찬송가 팩",
    val version: Int = 1,
    val hymns: List<HymnPackEntry>,
)

/**
 * 로컬 645곡 찬송가 JSON 팩 코덱
 * - GitHub 공개 리포지토리에는 저작권 있는 645곡 본문을 올리지 않고,
 *   개인 사용 시 로컬 JSON 임포트 또는 추후 정식 라이선스 팩 교체로 무수정 확장 가능하게 지원합니다.
 */
object HymnPackCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun decode(rawJson: String): Result<HymnPackPayload> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "JSON 내용이 비어 있어요." }
        val payload = json.decodeFromString<HymnPackPayload>(trimmed)
        require(payload.hymns.isNotEmpty()) { "찬송가 항목(hymns)이 비어 있어요." }
        payload
    }

    fun encode(payload: HymnPackPayload): String = json.encodeToString(payload)

    fun encodeSampleTemplate(): String = encode(
        HymnPackPayload(
            packName = "로컬 찬송가 팩 예시",
            version = 1,
            hymns = listOf(
                HymnPackEntry(
                    number = 115,
                    title = "기쁘다 구주 오셨네",
                    referenceVerse = "눅 2:10",
                    lyrics = "1. 기쁘다 구주 오셨네 만백성 맞으라\n온 교회여 다 일어나 다 찬양하여라",
                    languageCode = "ko",
                    isPublicDomain = true,
                ),
            ),
        ),
    )
}
