package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.handadeulPressScale
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_book_2
import handadeul_bible.shared.generated.resources.ic_home
import handadeul_bible.shared.generated.resources.ic_mic
import handadeul_bible.shared.generated.resources.ic_music_note
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * 한다들성경 최종 하단 4탭 (부록은 홈 퀵버튼 및 예배 도구로 이동)
 */
enum class HandadeulTab(
    val iconRes: DrawableResource,
    val defaultLabel: String,
) {
    HOME(iconRes = Res.drawable.ic_home, defaultLabel = "홈"),
    BIBLE(iconRes = Res.drawable.ic_book_2, defaultLabel = "성경"),
    RECORDING(iconRes = Res.drawable.ic_mic, defaultLabel = "녹음"),
    HYMN(iconRes = Res.drawable.ic_music_note, defaultLabel = "찬양"),
}

@Composable
fun HandadeulBottomBar(
    selectedTab: HandadeulTab,
    onTabSelected: (HandadeulTab) -> Unit,
    modifier: Modifier = Modifier,
    labelProvider: (HandadeulTab) -> String = { it.defaultLabel },
    isRecordingActive: Boolean = false,
) {
    val extendedColors = HandadeulTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(extendedColors.backgroundTinted)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = extendedColors.divider,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalSafeDrawingPadding()
                .defaultMinSize(minHeight = HandadeulSizes.bottomBarHeight)
                .padding(horizontal = HandadeulSpacing.sm),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HandadeulTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val label = labelProvider(tab)
                val showRecordingDot = tab == HandadeulTab.RECORDING && isRecordingActive
                val interactionSource = remember { MutableInteractionSource() }
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        colorScheme.primary
                    } else {
                        extendedColors.textMuted
                    },
                    animationSpec = HandadeulMotion.colorSpec(),
                    label = "bottomBarTabContent",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .handadeulPressScale(
                            interactionSource = interactionSource,
                            targetScale = HandadeulMotion.PressScaleSubtle,
                        )
                        .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            role = Role.Tab,
                            onClick = { onTabSelected(tab) },
                        )
                        .semantics {
                            selected = isSelected
                            if (showRecordingDot) {
                                contentDescription = "$label, 녹음 진행 중"
                            }
                        }
                        .padding(vertical = HandadeulSpacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            painter = painterResource(tab.iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(HandadeulSizes.iconChrome),
                            tint = contentColor,
                        )
                        if (showRecordingDot) {
                            Box(
                                modifier = Modifier
                                    .size(HandadeulSizes.recordingDotSize)
                                    .clip(CircleShape)
                                    .background(extendedColors.recordingAccent),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(HandadeulSpacing.xs))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulBottomBarLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HandadeulBottomBar(
                selectedTab = HandadeulTab.BIBLE,
                onTabSelected = {},
                isRecordingActive = true,
            )
        }
    }
}

@Preview
@Composable
private fun HandadeulBottomBarDarkMongolianPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HandadeulBottomBar(
                selectedTab = HandadeulTab.HOME,
                onTabSelected = {},
                labelProvider = { tab ->
                    when (tab) {
                        HandadeulTab.HOME -> "Нүүр"
                        HandadeulTab.BIBLE -> "Библи"
                        HandadeulTab.RECORDING -> "Бичлэг"
                        HandadeulTab.HYMN -> "Магтаал"
                    }
                },
                isRecordingActive = true,
            )
        }
    }
}
