package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.handadeulPressScale
import org.jetbrains.compose.resources.painterResource

/**
 * 넓은 화면(>= 600dp: 가로 모드·폴더블·태블릿) 전용 좌측 내비게이션 레일
 * - 4개 최상위 탭(홈 · 성경 · 녹음 · 찬양)을 세로 레일로 배치
 * - 선택 시 필 인디케이터 + 프레스 스케일 피드백
 */
@Composable
fun HandadeulNavigationRail(
    selectedTab: HandadeulTab,
    onTabSelected: (HandadeulTab) -> Unit,
    modifier: Modifier = Modifier,
    labelProvider: (HandadeulTab) -> String = { it.defaultLabel },
    isRecordingActive: Boolean = false,
) {
    val extendedColors = HandadeulTheme.colors
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(extendedColors.backgroundTinted),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
                .width(HandadeulSizes.navigationRailWidth)
                .verticalScroll(rememberScrollState())
                .padding(vertical = HandadeulSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm, Alignment.CenterVertically),
        ) {
            HandadeulTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val label = labelProvider(tab)
                val showRecordingDot = tab == HandadeulTab.RECORDING && isRecordingActive
                val interactionSource = remember { MutableInteractionSource() }

                val indicatorColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.primaryContainer else extendedColors.backgroundTinted,
                    animationSpec = HandadeulMotion.colorSpec(),
                    label = "railIndicatorColor",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.primary else extendedColors.textMuted,
                    animationSpec = HandadeulMotion.colorSpec(),
                    label = "railContentColor",
                )

                Column(
                    modifier = Modifier
                        .handadeulPressScale(
                            interactionSource = interactionSource,
                            targetScale = HandadeulMotion.PressScaleSubtle,
                        )
                        .defaultMinSize(
                            minWidth = HandadeulSizes.minTouchTarget,
                            minHeight = HandadeulSizes.minTouchTarget,
                        )
                        .clip(HandadeulRadii.MdPlus)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = { onTabSelected(tab) },
                        )
                        .semantics {
                            selected = isSelected
                            if (showRecordingDot) {
                                contentDescription = "$label, 녹음 진행 중"
                            }
                        }
                        .padding(
                            horizontal = HandadeulSpacing.xs,
                            vertical = HandadeulSpacing.xs,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(
                                width = HandadeulSizes.railItemIndicatorWidth,
                                height = HandadeulSizes.railItemIndicatorHeight,
                            )
                            .clip(HandadeulRadii.Pill)
                            .background(indicatorColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                painter = painterResource(tab.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(HandadeulSizes.iconDefault),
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

        VerticalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = extendedColors.divider,
        )
    }
}

@Preview
@Composable
private fun HandadeulNavigationRailLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HandadeulNavigationRail(
                selectedTab = HandadeulTab.BIBLE,
                onTabSelected = {},
                isRecordingActive = true,
            )
        }
    }
}

@Preview
@Composable
private fun HandadeulNavigationRailDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HandadeulNavigationRail(
                selectedTab = HandadeulTab.HOME,
                onTabSelected = {},
                isRecordingActive = true,
            )
        }
    }
}
