package com.tsungmn.handadeulbible.ui.navigation

import androidx.compose.runtime.Immutable

/**
 * 앱 전역 테마 모드
 */
enum class HandadeulThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * 전역 미니 플레이어 상태 (HandadeulBottomBar 바로 위 노출)
 */
@Immutable
data class MiniPlayerState(
    val isVisible: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val isPlaying: Boolean = false,
    val supportsLyricMode: Boolean = false,
    val isWithLyrics: Boolean = true,
)

/**
 * App.kt 최상위에서 호이스팅하는 전역 상태
 */
@Immutable
data class GlobalAppState(
    val themeMode: HandadeulThemeMode = HandadeulThemeMode.SYSTEM,
    val isWorshipMode: Boolean = false,
    val baseScriptureScale: Float = DEFAULT_SCRIPTURE_SCALE,
    val isRecordingActive: Boolean = false,
    val uiLanguageCode: String = "ko",
    val miniPlayer: MiniPlayerState = MiniPlayerState(),
)

/**
 * 예배 모드 활성화 시 시스템/사용자 설정과 무관하게 어두운 예배당 보호를 위해 다크 테마를 강제합니다.
 */
fun GlobalAppState.resolveDarkTheme(systemDark: Boolean): Boolean {
    if (isWorshipMode) return true
    return when (themeMode) {
        HandadeulThemeMode.SYSTEM -> systemDark
        HandadeulThemeMode.LIGHT -> false
        HandadeulThemeMode.DARK -> true
    }
}

/**
 * 기본 말씀 글자 크기를 기준으로, 예배 모드 활성화 시 원거리·어두운 조명 가독성을 위해 1단계 추가 확대합니다.
 */
fun GlobalAppState.resolveScriptureScale(): Float {
    return if (isWorshipMode) {
        (baseScriptureScale * WORSHIP_SCRIPTURE_SCALE).coerceAtMost(MAX_SCRIPTURE_SCALE)
    } else {
        baseScriptureScale
    }
}

private const val DEFAULT_SCRIPTURE_SCALE = 1.0f
private const val WORSHIP_SCRIPTURE_SCALE = 1.15f
private const val MAX_SCRIPTURE_SCALE = 1.50f
