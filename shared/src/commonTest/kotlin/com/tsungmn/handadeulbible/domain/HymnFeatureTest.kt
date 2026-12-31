package com.tsungmn.handadeulbible.domain

import com.tsungmn.handadeulbible.domain.hymn.HymnPackCodec
import com.tsungmn.handadeulbible.domain.hymn.HymnPackEntry
import com.tsungmn.handadeulbible.domain.hymn.HymnPackPayload
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.domain.model.HymnSortOption
import com.tsungmn.handadeulbible.ui.screens.hymn.HymnSearchMatcher
import com.tsungmn.handadeulbible.ui.screens.hymn.HymnUiState
import com.tsungmn.handadeulbible.ui.screens.hymn.formatHymnTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HymnFeatureTest {

    private val sampleHymns = listOf(
        HymnItem("hymn_ko_1", 1, "ko", "만복의 근원 하나님", "시 100:1-2", "온 백성 찬송드리고"),
        HymnItem("hymn_ko_115", 115, "ko", "기쁘다 구주 오셨네", "눅 2:10", "만백성 맞으라 온 교회여"),
        HymnItem("hymn_ko_126", 126, "ko", "천사 찬송하기를", "눅 2:14", "거룩하신 구주께 영광"),
        HymnItem("hymn_ko_305", 305, "ko", "나 같은 죄인 살리신", "엡 2:8", "주 은혜 놀라워"),
    )

    @Test
    fun hymnPackCodecRoundTripAndValidation() {
        val payload = HymnPackPayload(
            packName = "테스트 팩",
            version = 1,
            hymns = listOf(
                HymnPackEntry(
                    number = 115,
                    title = "기쁘다 구주 오셨네",
                    lyrics = "기쁘다 구주 오셨네 만백성 맞으라",
                    referenceVerse = "눅 2:10",
                    isPublicDomain = true,
                ),
            ),
        )
        val encoded = HymnPackCodec.encode(payload)
        val decoded = HymnPackCodec.decode(encoded).getOrThrow()
        assertEquals(1, decoded.hymns.size)
        assertEquals(115, decoded.hymns.first().number)
        assertEquals("hymn_ko_115", decoded.hymns.first().toHymnItem().id)

        assertTrue(HymnPackCodec.decode("").isFailure)
        assertTrue(HymnPackCodec.decode("{invalid}").isFailure)
    }

    @Test
    fun searchMatcherSupportsNumberTitleLyricsChoseongAndHundredRange() {
        assertEquals(
            listOf("hymn_ko_115"),
            HymnSearchMatcher.filter(sampleHymns, "115", null).map { it.id },
        )
        assertEquals(
            listOf("hymn_ko_115"),
            HymnSearchMatcher.filter(sampleHymns, "ㄱㅃㄷ", null).map { it.id },
        )
        assertEquals(
            listOf("hymn_ko_305"),
            HymnSearchMatcher.filter(sampleHymns, "놀라워", null).map { it.id },
        )
        assertEquals(
            listOf("hymn_ko_115", "hymn_ko_126"),
            HymnSearchMatcher.filter(sampleHymns, "", 100).map { it.id },
        )
        assertEquals(
            listOf("hymn_ko_1"),
            HymnSearchMatcher.filter(sampleHymns, "", 0).map { it.id },
        )
    }

    @Test
    fun favoritesSortByNumberTitleAndRecentAdded() {
        val state = HymnUiState(
            isLoading = false,
            allHymns = sampleHymns,
            favoriteIds = setOf("hymn_ko_305", "hymn_ko_1", "hymn_ko_115"),
            favoriteAddedAt = mapOf(
                "hymn_ko_1" to 100L,
                "hymn_ko_115" to 300L,
                "hymn_ko_305" to 200L,
            ),
        )
        assertEquals(
            listOf(1, 115, 305),
            state.copy(favoritesSort = HymnSortOption.NUMBER).favoriteHymns.map { it.number },
        )
        assertEquals(
            listOf(115, 305, 1),
            state.copy(favoritesSort = HymnSortOption.TITLE).favoriteHymns.map { it.number },
        )
        assertEquals(
            listOf(115, 305, 1),
            state.copy(favoritesSort = HymnSortOption.RECENT_ADDED).favoriteHymns.map { it.number },
        )
    }

    @Test
    fun formatsHymnPlaybackTime() {
        assertEquals("00:00", formatHymnTime(0L))
        assertEquals("01:05", formatHymnTime(65_000L))
        assertEquals("03:00", formatHymnTime(180_000L))
    }

    @Test
    fun expandsLyricsLinearlyWithRefrainAfterEveryVerseAndInCardAmen() {
        val raw = """
            1. 참 반가운 성도여 다 이리 와서
            베들레헴 성내에 가 봅시다

            후렴. 왕 되신 주께 경배하세

            2. 구유에 누이신 아기를 보고

            3. 천사들 찬송하며 경배하세

            아멘
        """.trimIndent()
        val expanded = com.tsungmn.handadeulbible.domain.hymn.HymnLyricsExpander.expandLinear(raw)
        assertEquals(
            listOf("1절", "후렴", "2절", "후렴", "3절", "후렴"),
            expanded.map { it.label },
        )
        assertEquals(
            com.tsungmn.handadeulbible.domain.hymn.HymnLyricsSectionKind.REFRAIN,
            expanded.last().kind,
        )
        assertTrue(!expanded[1].body.contains("아멘"))
        assertTrue(expanded.last().body.endsWith("\n아멘"))
        assertTrue(!expanded.first().body.startsWith("1."))

        val preview = com.tsungmn.handadeulbible.domain.hymn.HymnLyricsExpander.extractPreviewLines(raw, maxLines = 4)
        assertTrue(preview.none { it.startsWith("1.") || it.startsWith("후렴") })
        assertEquals("참 반가운 성도여 다 이리 와서", preview.first())
    }

    @Test
    fun handlesNoRefrainWithAndWithoutAmen() {
        val withAmen = "1. 만복의 근원 하나님 온 백성 찬송드리고 아멘"
        val expandedAmen = com.tsungmn.handadeulbible.domain.hymn.HymnLyricsExpander.expandLinear(withAmen)
        assertEquals(listOf("1절"), expandedAmen.map { it.label })
        assertTrue(expandedAmen.first().body.endsWith("\n아멘"))

        val withoutAmen = "1. 나 같은 죄인 살리신\n\n2. 큰 죄악에서 건지신"
        val expandedPlain = com.tsungmn.handadeulbible.domain.hymn.HymnLyricsExpander.expandLinear(withoutAmen)
        assertEquals(listOf("1절", "2절"), expandedPlain.map { it.label })
        assertTrue(expandedPlain.none { it.body.contains("아멘") })
    }

    @Test
    fun activePlaybackQueueResolvesSubsetAndFallsBackToAllHymns() {
        val fullState = HymnUiState(
            isLoading = false,
            allHymns = sampleHymns,
        )
        assertEquals(
            listOf("hymn_ko_1", "hymn_ko_115", "hymn_ko_126", "hymn_ko_305"),
            fullState.activePlaybackQueue.map { it.id },
        )

        val playlistState = fullState.copy(
            activeQueueIds = listOf("hymn_ko_305", "missing_id", "hymn_ko_115"),
        )
        assertEquals(
            listOf("hymn_ko_305", "hymn_ko_115"),
            playlistState.activePlaybackQueue.map { it.id },
        )

        val missingOnlyState = fullState.copy(activeQueueIds = listOf("missing_only"))
        assertEquals(
            sampleHymns.map { it.id },
            missingOnlyState.activePlaybackQueue.map { it.id },
        )
    }
}
