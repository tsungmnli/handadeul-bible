package com.tsungmn.handadeulbible.core.platform

import androidx.compose.runtime.Composable

/**
 * 예배 모드 등 화면 꺼짐 방지가 필요한 동안 디스플레이 절전을 막습니다.
 */
@Composable
expect fun PlatformKeepScreenOn(enabled: Boolean)
