package com.tsungmn.handadeulbible.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes

/**
 * 한다들성경 반응형 창 너비 등급 (Phone / Foldable·Tablet Medium / Expanded)
 */
enum class HandadeulWindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

fun resolveWindowWidthClass(maxWidth: Dp): HandadeulWindowWidthClass = when {
    maxWidth >= HandadeulSizes.adaptiveExpandedBreakpoint -> HandadeulWindowWidthClass.EXPANDED
    maxWidth >= HandadeulSizes.adaptiveWideBreakpoint -> HandadeulWindowWidthClass.MEDIUM
    else -> HandadeulWindowWidthClass.COMPACT
}

/**
 * 현재 화면 하단 크롬(BottomBar)이 차지하는 높이.
 * - 세로/좁은 화면: HandadeulSizes.bottomBarHeight
 * - 넓은 화면(NavigationRail 모드): HandadeulElevation.flat
 */
val LocalBottomChromeInset = compositionLocalOf { HandadeulSizes.bottomBarHeight }

/**
 * 태블릿·폴더블 등 넓은 화면에서 본문/대시보드가 과도하게 퍼지지 않도록
 * 최대 너비를 제한하고 수평 중앙에 배치하는 반응형 래퍼.
 */
@Composable
fun AdaptiveContentContainer(
    maxWidth: Dp = HandadeulSizes.readableMaxWidth,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
            content = content,
        )
    }
}
