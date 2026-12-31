package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.BookIntroSection
import com.tsungmn.handadeulbible.domain.model.BookIntroduction
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme

/**
 * 성경 이해하기 전용 전체 페이지 (모달 지양, 한다들성경.fig `성경 - 성경 이해하기`)
 */
@Composable
fun BibleBookIntroScreen(
    bookName: String,
    introduction: BookIntroduction?,
    selectedLanguageCode: String,
    onSwitchLanguage: (String) -> Unit,
    onNavigateBack: () -> Unit,
    availableLanguages: List<LanguageInfo> = defaultIntroLanguages(),
    modifier: Modifier = Modifier,
) {
    PlatformBackHandler(enabled = true, onBack = onNavigateBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        HandadeulTopBar(
            title = introduction?.title ?: "$bookName 이해하기",
            onNavigateBack = onNavigateBack,
        )

        AdaptiveContentContainer(
            maxWidth = HandadeulSizes.readableMaxWidth,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalSafeDrawingPadding(),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = HandadeulSpacing.screenHorizontal,
                    end = HandadeulSpacing.screenHorizontal,
                    top = HandadeulSpacing.screenHorizontal,
                    bottom = HandadeulSpacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            Text(
                text = "해당 성경의 전체적인 내용을 정리했어요.",
                style = MaterialTheme.typography.bodyLarge,
                color = HandadeulTheme.colors.textMuted,
            )

            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
            ) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(
                        items = availableLanguages,
                        key = { it.code },
                        contentType = { "language_chip" },
                    ) { lang ->
                        ClipChip(
                            text = lang.nativeName,
                            selected = selectedLanguageCode == lang.code,
                            onClick = { onSwitchLanguage(lang.code) },
                        )
                    }
                }
            }

            if (introduction == null) {
                HandadeulEmptyState(
                    title = "해설이 아직 준비되지 않았어요",
                    description = "추후 언어팩 업데이트로 66권 전체 해설이 추가될 예정입니다.",
                )
            } else {
                introduction.sections.forEach { section ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        section.paragraphs.forEach { paragraph ->
                            Text(
                                text = paragraph,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

private fun defaultIntroLanguages(): List<LanguageInfo> = listOf(
    LanguageInfo("ko", "한국어", "HANGUL", "CHOSEONG", false, "noto_serif_kr"),
    LanguageInfo("en", "English", "LATIN", "ALPHABET", false, "noto_serif"),
    LanguageInfo("ja", "日本語", "CJK", "KANA", false, "noto_serif_jp"),
    LanguageInfo("zh-Hant", "繁體中文", "HAN", "PINYIN", false, "noto_serif_tc"),
    LanguageInfo("zh-Hans", "简体中文", "HAN", "PINYIN", false, "noto_serif_sc"),
    LanguageInfo("mn", "Монгол хэл", "CYRILLIC", "ALPHABET", false, "noto_serif"),
)

@Preview
@Composable
private fun BibleBookIntroScreenLightPreview() {
    HandadeulTheme(darkTheme = false) {
        BibleBookIntroScreen(
            bookName = "전도서",
            introduction = BookIntroduction(
                bookId = 21,
                languageCode = "ko",
                title = "전도서 이해하기",
                sections = listOf(
                    BookIntroSection(
                        heading = "생의 의미를 밝히는 책",
                        paragraphs = listOf(
                            "전도서는 하나님과 인간의 근원적인 관계 회복을 통해서만 참된 인생의 가치와 의미를 찾을 수 있음을 보여준다.",
                        ),
                    ),
                ),
            ),
            selectedLanguageCode = "ko",
            onSwitchLanguage = {},
            onNavigateBack = {},
        )
    }
}

@Preview
@Composable
private fun BibleBookIntroScreenDarkMongolianPreview() {
    HandadeulTheme(darkTheme = true) {
        BibleBookIntroScreen(
            bookName = "Номлогчийн үгс",
            introduction = BookIntroduction(
                bookId = 21,
                languageCode = "mn",
                title = "Номлогчийн үгсийг ойлгох",
                sections = listOf(
                    BookIntroSection(
                        heading = "Амьдралын утга учрыг нээх ном",
                        paragraphs = listOf(
                            "Энэхүү ном нь хүн зөвхөн өөрийн хүчээр бус, Бурхантай харилцах харилцаагаараа жинхэнэ утга учрыг олдог болохыг харуулдаг.",
                        ),
                    ),
                ),
            ),
            selectedLanguageCode = "mn",
            onSwitchLanguage = {},
            onNavigateBack = {},
        )
    }
}
