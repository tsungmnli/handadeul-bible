package com.tsungmn.handadeulbible.domain.bible

import androidx.compose.runtime.Immutable

@Immutable
data class BiblePackDescriptor(
    val translationId: String,
    val urls: List<String>,
    val estimatedSizeMb: Float,
    val copyrightNotice: String,
)

/**
 * 온디맨드 Wi-Fi 다운로드가 가능한 퍼블릭 도메인 성경 역본 카탈로그.
 * 저작권 협의가 필요한 역본(개역개정, 새번역, 몽골어 MBS 등)은 여기에 등록하지 않습니다.
 */
object BiblePackCatalog {
    private val packs: List<BiblePackDescriptor> = listOf(
        BiblePackDescriptor(
            translationId = "ko_krv_old",
            urls = listOf(
                "https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/KorRV.json",
                "https://raw.githubusercontent.com/thiagobodruk/bible/master/json/ko_krv.json",
            ),
            estimatedSizeMb = 3.8f,
            copyrightNotice = "Public Domain (개역한글 1961)",
        ),
        BiblePackDescriptor(
            translationId = "en_web",
            urls = listOf(
                "https://raw.githubusercontent.com/thiagobodruk/bible/master/json/en_web.json",
            ),
            estimatedSizeMb = 4.4f,
            copyrightNotice = "Public Domain (World English Bible)",
        ),
        BiblePackDescriptor(
            translationId = "en_kjv",
            urls = listOf(
                "https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/KJV.json",
                "https://raw.githubusercontent.com/thiagobodruk/bible/master/json/en_kjv.json",
            ),
            estimatedSizeMb = 4.8f,
            copyrightNotice = "Public Domain (King James Version 1769)",
        ),
        BiblePackDescriptor(
            translationId = "en_asv",
            urls = listOf(
                "https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/ASV.json",
                "https://raw.githubusercontent.com/thiagobodruk/bible/master/json/en_asv.json",
            ),
            estimatedSizeMb = 4.7f,
            copyrightNotice = "Public Domain (American Standard Version 1901)",
        ),
        BiblePackDescriptor(
            translationId = "ja_kougo",
            urls = listOf(
                "https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/JapKougo.json",
            ),
            estimatedSizeMb = 5.2f,
            copyrightNotice = "Public Domain (口語訳 1955)",
        ),
        BiblePackDescriptor(
            translationId = "zh_cuv_t",
            urls = listOf(
                "https://raw.githubusercontent.com/scrollmapper/bible_databases/master/formats/json/ChiUn.json",
            ),
            estimatedSizeMb = 3.6f,
            copyrightNotice = "Public Domain (和合本 繁體)",
        ),
        BiblePackDescriptor(
            translationId = "zh_cuv_s",
            urls = listOf(
                "https://raw.githubusercontent.com/thiagobodruk/bible/master/json/zh_cunpss-shen.json",
            ),
            estimatedSizeMb = 3.4f,
            copyrightNotice = "Public Domain (和合本 简体)",
        ),
    )

    private val byId: Map<String, BiblePackDescriptor> = packs.associateBy { it.translationId }

    fun all(): List<BiblePackDescriptor> = packs

    fun find(translationId: String): BiblePackDescriptor? = byId[translationId]
}
