package com.tsungmn.handadeulbible.core.platform

import androidx.compose.runtime.Composable

/**
 * 앱의 유효 테마(라이트/다크/예배 모드)에 맞춰 상태 바 및 내비게이션 바 아이콘 색상을 동기화합니다.
 */
@Composable
expect fun PlatformSystemBarsAppearance(darkTheme: Boolean)
