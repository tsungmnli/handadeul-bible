package com.tsungmn.handadeulbible.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_arrow_back
import handadeul_bible.shared.generated.resources.ic_dark_mode
import handadeul_bible.shared.generated.resources.ic_tune
import org.jetbrains.compose.resources.painterResource

/**
 * 한다들성경 공통 상단 바 (Figma: 헤더)
 * - Edge-to-edge 대응: statusBarsPadding 내장
 * - 뒤로 가기 아이콘은 28dp이지만 터치 영역은 48dp×48dp 확보
 */
@Composable
fun HandadeulTopBar(
    title: String? = null,
    onNavigateBack: (() -> Unit)? = null,
    backContentDescription: String = "뒤로 가기",
    tintedBackground: Boolean = false,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val backgroundColor = if (tintedBackground) {
        HandadeulTheme.colors.backgroundTinted
    } else {
        MaterialTheme.colorScheme.background
    }

    val startPadding = if (onNavigateBack != null) {
        HandadeulSpacing.xs
    } else {
        HandadeulSpacing.screenHorizontal
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .statusBarsPadding()
            .horizontalSafeDrawingPadding()
            .defaultMinSize(minHeight = HandadeulSizes.topBarHeight)
            .padding(start = startPadding, end = HandadeulSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onNavigateBack != null) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = backContentDescription,
                    modifier = Modifier.size(HandadeulSizes.iconChrome),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(modifier = Modifier.width(HandadeulSpacing.xs))
        }

        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

@Preview
@Composable
private fun HandadeulTopBarLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                HandadeulTopBar(
                    title = "한다들",
                    tintedBackground = true,
                    actions = {
                        IconButton(
                            onClick = {},
                            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_dark_mode),
                                contentDescription = "예배 모드",
                                modifier = Modifier.size(HandadeulSizes.iconChrome),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        IconButton(
                            onClick = {},
                            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_tune),
                                contentDescription = "설정",
                                modifier = Modifier.size(HandadeulSizes.iconChrome),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    },
                )
                HandadeulTopBar(
                    title = "Эхлэл 1-р бүлэг (창세기 1장)",
                    onNavigateBack = {},
                )
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulTopBarDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                HandadeulTopBar(
                    title = "한다들",
                    tintedBackground = true,
                    actions = {
                        IconButton(
                            onClick = {},
                            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_tune),
                                contentDescription = "설정",
                                modifier = Modifier.size(HandadeulSizes.iconChrome),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    },
                )
                HandadeulTopBar(
                    title = "전도서 이해하기",
                    onNavigateBack = {},
                )
            }
        }
    }
}
