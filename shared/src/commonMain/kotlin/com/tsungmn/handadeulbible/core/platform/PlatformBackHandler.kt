package com.tsungmn.handadeulbible.core.platform

import androidx.compose.runtime.Composable

/**
 * 크로스플랫폼 시스템 뒤로가기 핸들러
 * - Android: androidx.activity.compose.BackHandler로 위임하여 predictive-back 축소 왜곡 방지 및 일관된 뒤로가기 제어
 * - iOS: No-op (iOS 네비게이션 제스처/상단 버튼 사용)
 */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)
