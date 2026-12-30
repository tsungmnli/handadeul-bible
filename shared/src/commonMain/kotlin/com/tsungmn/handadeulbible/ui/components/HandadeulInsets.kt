package com.tsungmn.handadeulbible.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 가로 모드(랜드스케이프)에서 전면 카메라 컷아웃(좌/우)과 안드로이드 3버튼 측면 내비게이션 바를
 * 안전하게 비켜나도록 수평 안전 영역 패딩만 적용합니다. (세로 모드에서는 0dp)
 */
@Composable
fun Modifier.horizontalSafeDrawingPadding(): Modifier =
    this.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
