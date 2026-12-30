package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.domain.model.BookIntroSection
import com.tsungmn.handadeulbible.domain.model.BookIntroduction
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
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
    modifier: Modifier = Modifier,
) {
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .horizontalSafeDrawingPadding()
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

            Row(horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                ClipChip(
                    text = "한국어",
                    selected = selectedLanguageCode == "ko",
                    onClick = { onSwitchLanguage("ko") },
                )
                ClipChip(
                    text = "Монгол хэл",
                    selected = selectedLanguageCode == "mn",
                    onClick = { onSwitchLanguage("mn") },
                )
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
