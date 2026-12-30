/**
 * 한다들성경 (Handadeul Bible) — Compose Multiplatform Material 3 Theme
 *
 * Source of Truth:
 *   - 한다들성경.fig (page-1)
 *   - .agents/docs/design/DESIGN.md
 *   - .agents/docs/design/tokens.json
 *
 * 위치 및 리소스 가이드:
 *   - Theme 경로: shared/src/commonMain/kotlin/com/tsungmn/handadeulbible/ui/theme/HandadeulTheme.kt
 *   - 폰트 리소스: shared/src/commonMain/composeResources/font/
 *   - 생성 리소스 import: handadeul_bible.shared.generated.resources.Res
 *   - 폰트 파일을 배치한 뒤 FontFamily 기본값을 org.jetbrains.compose.resources.Font(Res.font.*)로 연결하십시오.
 *     - UI Sans: Pretendard (Light 300, Regular 400, Medium 500, Bold 700)
 *     - Scripture Serif: Noto Serif KR + Noto Serif Cyrillic (Regular 400)
 *   - 이 파일 외의 UI 코드에서는 Color(0xFF...) 하드코딩을 금지합니다.
 */
package com.tsungmn.handadeulbible.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.noto_serif_kr_regular
import handadeul_bible.shared.generated.resources.noto_serif_regular
import handadeul_bible.shared.generated.resources.pretendard_bold
import handadeul_bible.shared.generated.resources.pretendard_light
import handadeul_bible.shared.generated.resources.pretendard_medium
import handadeul_bible.shared.generated.resources.pretendard_regular
import org.jetbrains.compose.resources.Font

/**
 * raw hex constants — 본 파일 내부에서만 private으로 참조합니다.
 * 주의: Figma Component Set 편집용 점선 컬러(#9747FF, #8A38F5, #7B61FF)는 절대 추가하지 마십시오.
 */
private object HandadeulPalette {
    // Light (exact from 한다들성경.fig Variables & page-1)
    val LightPrimary = Color(0xFF5D5FA8)
    val LightOnPrimary = Color(0xFFFFFFFF)
    val LightPrimaryContainer = Color(0xFFDEDAFE)
    val LightOnPrimaryContainer = Color(0xFF170E2B)
    val LightSelectedSurface = Color(0xFFE0E0F1)
    val LightSelectedButtonSurface = Color(0xFFE5E6FA)
    val LightSelectedButtonBorder = Color(0xFF6769B3)
    val LightBackground = Color(0xFFF1F1F9)
    val LightBackgroundTinted = Color(0xFFF2F1FF)
    val LightOnBackground = Color(0xFF1C1B1F)
    val LightSurface = Color(0xFFFFFFFF)
    val LightOnSurface = Color(0xFF1C1B1F)
    val LightSurfaceSubtle = Color(0xFFF9FAFB)
    val LightSurfaceVariant = Color(0xFF9A9CC9)
    val LightOnSurfaceVariant = Color(0xFF333333)
    val LightTextMuted = Color(0xFF666666)
    val LightTextInactive = Color(0xFF576672)
    val LightOutline = Color(0xFFCCCCCC)
    val LightOutlineVariant = Color(0xFFD1D6DA)
    val LightDivider = Color(0xFFEEEEEE)
    val LightDisabledPrimaryContainer = Color(0xFFB7B8D8)
    val LightDisabledPrimaryContent = Color(0xFFF4F4F6)
    val LightDisabledNeutralContainer = Color(0xFFE2E2E2)
    val LightUncheckedRowSurface = Color(0xFFE0E0E0)
    val LightProgressTrack = Color(0xFFDDDDDD)
    val LightRecordingAccent = Color(0xFFF76E6E)
    val LightOnError = Color(0xFFFFFFFF)
    val LightVerseHighlight = Color(0xFFFFEAA7)
    val LightOnVerseHighlight = Color(0xFF1C1B1F)
    val LightScrim = Color(0x66000000)

    // Light 6-color verse highlight palette
    val LightHighlightYellowContainer = Color(0xFFFFF0B3)
    val LightHighlightYellowSwatch = Color(0xFFF7D560)
    val LightHighlightPeachContainer = Color(0xFFFFDCC2)
    val LightHighlightPeachSwatch = Color(0xFFF5B27E)
    val LightHighlightCoralContainer = Color(0xFFFFCCCC)
    val LightHighlightCoralSwatch = Color(0xFFF28B82)
    val LightHighlightPinkContainer = Color(0xFFFACAE2)
    val LightHighlightPinkSwatch = Color(0xFFF288B8)
    val LightHighlightMintContainer = Color(0xFFC4F0E0)
    val LightHighlightMintSwatch = Color(0xFF6DD4AE)
    val LightHighlightSkyContainer = Color(0xFFC7E5FF)
    val LightHighlightSkySwatch = Color(0xFF7BBDF5)

    // Dark (harmonized indigo-slate palette, WCAG AA >= 4.5:1)
    val DarkPrimary = Color(0xFFB8BAFF)
    val DarkOnPrimary = Color(0xFF1E1F4B)
    val DarkPrimaryContainer = Color(0xFF383A73)
    val DarkOnPrimaryContainer = Color(0xFFE9E7FF)
    val DarkSelectedSurface = Color(0xFF27284A)
    val DarkSelectedButtonSurface = Color(0xFF2B2D54)
    val DarkSelectedButtonBorder = Color(0xFF9FA2F0)
    val DarkBackground = Color(0xFF111118)
    val DarkBackgroundTinted = Color(0xFF171724)
    val DarkOnBackground = Color(0xFFECECF5)
    val DarkSurface = Color(0xFF1B1B26)
    val DarkOnSurface = Color(0xFFECECF5)
    val DarkSurfaceSubtle = Color(0xFF222230)
    val DarkSurfaceVariant = Color(0xFF2C2D42)
    val DarkOnSurfaceVariant = Color(0xFFB5B6CC)
    val DarkTextMuted = Color(0xFF8E90AA)
    val DarkTextInactive = Color(0xFF7A7C96)
    val DarkOutline = Color(0xFF3E3F57)
    val DarkOutlineVariant = Color(0xFF2D2E42)
    val DarkDivider = Color(0xFF252638)
    val DarkDisabledPrimaryContainer = Color(0xFF353652)
    val DarkDisabledPrimaryContent = Color(0xFF7A7C96)
    val DarkDisabledNeutralContainer = Color(0xFF2A2B3B)
    val DarkUncheckedRowSurface = Color(0xFF262738)
    val DarkProgressTrack = Color(0xFF2D2E42)
    val DarkRecordingAccent = Color(0xFFFF8585)
    val DarkOnError = Color(0xFF3B0B0B)
    val DarkVerseHighlight = Color(0xFF5A4C1E)
    val DarkOnVerseHighlight = Color(0xFFFFF6D6)
    val DarkScrim = Color(0x99000000)

    // Dark 6-color verse highlight palette (low glare, WCAG AA >= 4.5:1)
    val DarkHighlightContent = Color(0xFFF2F2FA)
    val DarkHighlightYellowContainer = Color(0xFF4D411A)
    val DarkHighlightYellowSwatch = Color(0xFFE6C86E)
    val DarkHighlightPeachContainer = Color(0xFF52361F)
    val DarkHighlightPeachSwatch = Color(0xFFE6A26C)
    val DarkHighlightCoralContainer = Color(0xFF542929)
    val DarkHighlightCoralSwatch = Color(0xFFE6837D)
    val DarkHighlightPinkContainer = Color(0xFF4E273E)
    val DarkHighlightPinkSwatch = Color(0xFFE080B2)
    val DarkHighlightMintContainer = Color(0xFF1D473B)
    val DarkHighlightMintSwatch = Color(0xFF6AC8A6)
    val DarkHighlightSkyContainer = Color(0xFF1E3D59)
    val DarkHighlightSkySwatch = Color(0xFF74B2EB)
}

val HandadeulLightColorScheme: ColorScheme = lightColorScheme(
    primary = HandadeulPalette.LightPrimary,
    onPrimary = HandadeulPalette.LightOnPrimary,
    primaryContainer = HandadeulPalette.LightPrimaryContainer,
    onPrimaryContainer = HandadeulPalette.LightOnPrimaryContainer,
    secondary = HandadeulPalette.LightPrimary,
    onSecondary = HandadeulPalette.LightOnPrimary,
    secondaryContainer = HandadeulPalette.LightSelectedSurface,
    onSecondaryContainer = HandadeulPalette.LightOnSurface,
    background = HandadeulPalette.LightBackground,
    onBackground = HandadeulPalette.LightOnBackground,
    surface = HandadeulPalette.LightSurface,
    onSurface = HandadeulPalette.LightOnSurface,
    surfaceVariant = HandadeulPalette.LightSurfaceVariant,
    onSurfaceVariant = HandadeulPalette.LightOnSurfaceVariant,
    outline = HandadeulPalette.LightOutline,
    outlineVariant = HandadeulPalette.LightOutlineVariant,
    error = HandadeulPalette.LightRecordingAccent,
    onError = HandadeulPalette.LightOnError,
    scrim = HandadeulPalette.LightScrim,
)

val HandadeulDarkColorScheme: ColorScheme = darkColorScheme(
    primary = HandadeulPalette.DarkPrimary,
    onPrimary = HandadeulPalette.DarkOnPrimary,
    primaryContainer = HandadeulPalette.DarkPrimaryContainer,
    onPrimaryContainer = HandadeulPalette.DarkOnPrimaryContainer,
    secondary = HandadeulPalette.DarkPrimary,
    onSecondary = HandadeulPalette.DarkOnPrimary,
    secondaryContainer = HandadeulPalette.DarkSelectedSurface,
    onSecondaryContainer = HandadeulPalette.DarkOnSurface,
    background = HandadeulPalette.DarkBackground,
    onBackground = HandadeulPalette.DarkOnBackground,
    surface = HandadeulPalette.DarkSurface,
    onSurface = HandadeulPalette.DarkOnSurface,
    surfaceVariant = HandadeulPalette.DarkSurfaceVariant,
    onSurfaceVariant = HandadeulPalette.DarkOnSurfaceVariant,
    outline = HandadeulPalette.DarkOutline,
    outlineVariant = HandadeulPalette.DarkOutlineVariant,
    error = HandadeulPalette.DarkRecordingAccent,
    onError = HandadeulPalette.DarkOnError,
    scrim = HandadeulPalette.DarkScrim,
)

/**
 * 다중 색상 하이라이트 시맨틱 키 (Figma: 성경 구절 하이라이트 6색)
 */
enum class VerseHighlightColor(val key: String) {
    YELLOW("yellow"),
    PEACH("peach"),
    CORAL("coral"),
    PINK("pink"),
    MINT("mint"),
    SKY("sky"),
    ;

    companion object {
        fun fromKey(key: String?): VerseHighlightColor? = when (key) {
            null -> null
            "default" -> YELLOW
            else -> entries.firstOrNull { it.key == key }
        }
    }
}

@Immutable
data class VerseHighlightColors(
    val container: Color,
    val content: Color,
    val swatch: Color,
)

/**
 * Material 3 기본 슬롯으로 표현되지 않는 한다들성경 전용 시맨틱 컬러 토큰
 */
@Immutable
data class HandadeulExtendedColors(
    val selectedSurface: Color,
    val selectedButtonSurface: Color,
    val selectedButtonBorder: Color,
    val backgroundTinted: Color,
    val surfaceSubtle: Color,
    val textMuted: Color,
    val textInactive: Color,
    val divider: Color,
    val disabledPrimaryContainer: Color,
    val disabledPrimaryContent: Color,
    val disabledNeutralContainer: Color,
    val uncheckedRowSurface: Color,
    val progressTrack: Color,
    val recordingAccent: Color,
    val verseHighlight: Color,
    val onVerseHighlight: Color,
    val highlightPalette: Map<VerseHighlightColor, VerseHighlightColors>,
) {
    fun highlightFor(key: String?): VerseHighlightColors? {
        val colorEnum = VerseHighlightColor.fromKey(key) ?: return null
        return highlightPalette[colorEnum]
    }
}

val LightHandadeulExtendedColors = HandadeulExtendedColors(
    selectedSurface = HandadeulPalette.LightSelectedSurface,
    selectedButtonSurface = HandadeulPalette.LightSelectedButtonSurface,
    selectedButtonBorder = HandadeulPalette.LightSelectedButtonBorder,
    backgroundTinted = HandadeulPalette.LightBackgroundTinted,
    surfaceSubtle = HandadeulPalette.LightSurfaceSubtle,
    textMuted = HandadeulPalette.LightTextMuted,
    textInactive = HandadeulPalette.LightTextInactive,
    divider = HandadeulPalette.LightDivider,
    disabledPrimaryContainer = HandadeulPalette.LightDisabledPrimaryContainer,
    disabledPrimaryContent = HandadeulPalette.LightDisabledPrimaryContent,
    disabledNeutralContainer = HandadeulPalette.LightDisabledNeutralContainer,
    uncheckedRowSurface = HandadeulPalette.LightUncheckedRowSurface,
    progressTrack = HandadeulPalette.LightProgressTrack,
    recordingAccent = HandadeulPalette.LightRecordingAccent,
    verseHighlight = HandadeulPalette.LightVerseHighlight,
    onVerseHighlight = HandadeulPalette.LightOnVerseHighlight,
    highlightPalette = mapOf(
        VerseHighlightColor.YELLOW to VerseHighlightColors(
            container = HandadeulPalette.LightHighlightYellowContainer,
            content = HandadeulPalette.LightOnVerseHighlight,
            swatch = HandadeulPalette.LightHighlightYellowSwatch,
        ),
        VerseHighlightColor.PEACH to VerseHighlightColors(
            container = HandadeulPalette.LightHighlightPeachContainer,
            content = HandadeulPalette.LightOnVerseHighlight,
            swatch = HandadeulPalette.LightHighlightPeachSwatch,
        ),
        VerseHighlightColor.CORAL to VerseHighlightColors(
            container = HandadeulPalette.LightHighlightCoralContainer,
            content = HandadeulPalette.LightOnVerseHighlight,
            swatch = HandadeulPalette.LightHighlightCoralSwatch,
        ),
        VerseHighlightColor.PINK to VerseHighlightColors(
            container = HandadeulPalette.LightHighlightPinkContainer,
            content = HandadeulPalette.LightOnVerseHighlight,
            swatch = HandadeulPalette.LightHighlightPinkSwatch,
        ),
        VerseHighlightColor.MINT to VerseHighlightColors(
            container = HandadeulPalette.LightHighlightMintContainer,
            content = HandadeulPalette.LightOnVerseHighlight,
            swatch = HandadeulPalette.LightHighlightMintSwatch,
        ),
        VerseHighlightColor.SKY to VerseHighlightColors(
            container = HandadeulPalette.LightHighlightSkyContainer,
            content = HandadeulPalette.LightOnVerseHighlight,
            swatch = HandadeulPalette.LightHighlightSkySwatch,
        ),
    ),
)

val DarkHandadeulExtendedColors = HandadeulExtendedColors(
    selectedSurface = HandadeulPalette.DarkSelectedSurface,
    selectedButtonSurface = HandadeulPalette.DarkSelectedButtonSurface,
    selectedButtonBorder = HandadeulPalette.DarkSelectedButtonBorder,
    backgroundTinted = HandadeulPalette.DarkBackgroundTinted,
    surfaceSubtle = HandadeulPalette.DarkSurfaceSubtle,
    textMuted = HandadeulPalette.DarkTextMuted,
    textInactive = HandadeulPalette.DarkTextInactive,
    divider = HandadeulPalette.DarkDivider,
    disabledPrimaryContainer = HandadeulPalette.DarkDisabledPrimaryContainer,
    disabledPrimaryContent = HandadeulPalette.DarkDisabledPrimaryContent,
    disabledNeutralContainer = HandadeulPalette.DarkDisabledNeutralContainer,
    uncheckedRowSurface = HandadeulPalette.DarkUncheckedRowSurface,
    progressTrack = HandadeulPalette.DarkProgressTrack,
    recordingAccent = HandadeulPalette.DarkRecordingAccent,
    verseHighlight = HandadeulPalette.DarkVerseHighlight,
    onVerseHighlight = HandadeulPalette.DarkOnVerseHighlight,
    highlightPalette = mapOf(
        VerseHighlightColor.YELLOW to VerseHighlightColors(
            container = HandadeulPalette.DarkHighlightYellowContainer,
            content = HandadeulPalette.DarkHighlightContent,
            swatch = HandadeulPalette.DarkHighlightYellowSwatch,
        ),
        VerseHighlightColor.PEACH to VerseHighlightColors(
            container = HandadeulPalette.DarkHighlightPeachContainer,
            content = HandadeulPalette.DarkHighlightContent,
            swatch = HandadeulPalette.DarkHighlightPeachSwatch,
        ),
        VerseHighlightColor.CORAL to VerseHighlightColors(
            container = HandadeulPalette.DarkHighlightCoralContainer,
            content = HandadeulPalette.DarkHighlightContent,
            swatch = HandadeulPalette.DarkHighlightCoralSwatch,
        ),
        VerseHighlightColor.PINK to VerseHighlightColors(
            container = HandadeulPalette.DarkHighlightPinkContainer,
            content = HandadeulPalette.DarkHighlightContent,
            swatch = HandadeulPalette.DarkHighlightPinkSwatch,
        ),
        VerseHighlightColor.MINT to VerseHighlightColors(
            container = HandadeulPalette.DarkHighlightMintContainer,
            content = HandadeulPalette.DarkHighlightContent,
            swatch = HandadeulPalette.DarkHighlightMintSwatch,
        ),
        VerseHighlightColor.SKY to VerseHighlightColors(
            container = HandadeulPalette.DarkHighlightSkyContainer,
            content = HandadeulPalette.DarkHighlightContent,
            swatch = HandadeulPalette.DarkHighlightSkySwatch,
        ),
    ),
)

val LocalHandadeulColors = staticCompositionLocalOf { LightHandadeulExtendedColors }

/**
 * 5dp 기반 스페이싱 스케일 (한다들성경.fig auto-layout 기준)
 */
object HandadeulSpacing {
    val xxs: Dp = 2.dp
    val xs: Dp = 5.dp
    val sm: Dp = 10.dp
    val md: Dp = 15.dp
    val lg: Dp = 20.dp
    val xl: Dp = 30.dp
    val xxl: Dp = 40.dp

    val screenHorizontal: Dp = 20.dp
    val overlayHorizontal: Dp = 25.dp
}

/**
 * 고정 크롬 및 공통 컴포넌트 규격
 */
object HandadeulSizes {
    val topBarHeight: Dp = 78.dp
    val homeTopBarHeight: Dp = 79.dp
    val bottomBarHeight: Dp = 75.dp
    val buttonHeight: Dp = 54.dp
    val recordingToolbarHeight: Dp = 52.dp
    val floatingDockHeight: Dp = 62.dp
    val floatingDockItemSize: Dp = 52.dp
    val recordingMicFabSize: Dp = 72.dp
    val homeMicButtonSize: Dp = 50.dp
    val progressBarHeight: Dp = 6.dp
    val minTouchTarget: Dp = 48.dp
    val verseNumberWidth: Dp = 25.dp
    val iconInline: Dp = 20.dp
    val iconDefault: Dp = 24.dp
    val iconChrome: Dp = 28.dp
    val recordingDotSize: Dp = 8.dp
    val indicatorHeight: Dp = 2.dp
    val sheetHandleWidth: Dp = 36.dp
    val sheetHandleHeight: Dp = 4.dp
    val spinnerSize: Dp = 20.dp
    val spinnerStroke: Dp = 2.dp
    val readingPlanCardMinHeight: Dp = 88.dp
    val longCheckboxMinHeight: Dp = 54.dp
    val selectionBadgeSize: Dp = 20.dp
    val iconShortcut: Dp = 32.dp
    val iconHero: Dp = 42.dp
    val miniPlayerHeight: Dp = 60.dp
    val skeletonLineTitle: Dp = 20.dp
    val skeletonLineBody: Dp = 14.dp
    val skeletonCardDefault: Dp = 96.dp
    val recordingStatusDotSize: Dp = 10.dp
    val homeMicIconSize: Dp = 30.dp
    val homeBannerMinHeight: Dp = 118.dp
    val homeSectionGap: Dp = 25.dp
    val homeCompactPillHeight: Dp = 34.dp
    val homeShortcutItemWidth: Dp = 64.dp
    val chapterGridCellSize: Dp = 48.dp
    val bibleBookGridCellMinHeight: Dp = 48.dp
    val bibleModeSwitchHeight: Dp = 48.dp
    val highlightSwatchSize: Dp = 28.dp
    val verseGroupBarWidth: Dp = 3.dp
    val utilityBarPillHeight: Dp = 44.dp
    val autoScrollSpeedDisplayWidth: Dp = 68.dp
    val speedStepDotSize: Dp = 6.dp
    val bibleTabStripHeight: Dp = 40.dp
    val bibleTabChipHeight: Dp = 32.dp
    val splitTopBarHeight: Dp = 46.dp
    val splitPaneHeaderHeight: Dp = 40.dp
    val splitDividerTouchSize: Dp = 20.dp
    val splitDividerGripLength: Dp = 36.dp
    val splitDividerGripThickness: Dp = 4.dp
    val splitWideLayoutBreakpoint: Dp = 600.dp
    val memoToolbarHeight: Dp = 54.dp
    val memoTextMinHeight: Dp = 140.dp
    val drawingCanvasHeight: Dp = 280.dp
    val drawingThumbnailHeight: Dp = 112.dp
    val drawingSwatchSize: Dp = 26.dp
    val splitPaneTabStripHeight: Dp = 34.dp
    val splitPaneTabChipHeight: Dp = 26.dp
    val splitPartnerDotSize: Dp = 5.dp
    val compactTopBarHeight: Dp = 52.dp
    val landscapeSearchRailWidth: Dp = 112.dp
    val landscapeSearchBreakpoint: Dp = 600.dp
    val sheetTwoColumnBreakpoint: Dp = 480.dp
    val tabCloseIconSize: Dp = 14.dp
    val tabMenuMinWidth: Dp = 180.dp
    val splitFocusAccentThickness: Dp = 2.dp
    val splitSwapSlideOffset: Dp = 32.dp
    val tabChipClosableMinWidth: Dp = 88.dp
    val tabCloseDividerHeight: Dp = 14.dp
    val compactPillMinHeight: Dp = 30.dp
    val splitPaneCompactHeaderHeight: Dp = 34.dp
    val noMinimumTouchSize: Dp = Dp.Unspecified
    val tabChipMaxWidth: Dp = 160.dp
    val tabCloseHitSize: Dp = 22.dp
    val compactSwatchTouchSize: Dp = 36.dp
    val compactSwatchSize: Dp = 22.dp
    val compactSelectionActionWidth: Dp = 44.dp
    val landscapeDockDividerHeight: Dp = 24.dp
    val recordingWaveformHeight: Dp = 72.dp
    val recordingCompactWaveformHeight: Dp = 32.dp
    val recordingWaveformBarWidth: Dp = 4.dp
    val audioScrubTrackHeight: Dp = 6.dp
    val audioScrubTouchHeight: Dp = 32.dp
    val audioPlayButtonSize: Dp = 52.dp
    val sermonNoteMinHeight: Dp = 104.dp
    val passageChipHeight: Dp = 34.dp
    val passageChipRemoveWidth: Dp = 32.dp
    val timestampComposerMinHeight: Dp = 44.dp
    val readingPlanBookCardWidth: Dp = 144.dp
    val calendarDayCellSize: Dp = 40.dp
}

object HandadeulRadii {
    val xs: Dp = 3.dp
    val sm: Dp = 5.dp
    val md: Dp = 10.dp
    val mdPlus: Dp = 12.dp
    val lg: Dp = 15.dp
    val chip: Dp = 17.dp
    val pill: Dp = 25.dp
    val sheetTop: Dp = 30.dp

    val SheetTop = RoundedCornerShape(topStart = sheetTop, topEnd = sheetTop)
    val Chip = RoundedCornerShape(chip)
    val Pill = RoundedCornerShape(pill)
    val MdPlus = RoundedCornerShape(mdPlus)
    val ProgressTrack = RoundedCornerShape(xs)
}

object HandadeulBorders {
    val defaultWidth: Dp = 1.dp
    val selectedWidth: Dp = 2.dp
    val selectionCircleWidth: Dp = 1.5.dp
}

object HandadeulElevation {
    val flat: Dp = 0.dp
    /** 2단 플로팅 버튼(TwoTierFloatingActionDock) 및 모달 시트 전용 */
    val floatingDock: Dp = 4.dp
}

val HandadeulShapes = Shapes(
    extraSmall = RoundedCornerShape(HandadeulRadii.xs),
    small = RoundedCornerShape(HandadeulRadii.sm),
    medium = RoundedCornerShape(HandadeulRadii.md),
    large = RoundedCornerShape(HandadeulRadii.lg),
    extraLarge = HandadeulRadii.SheetTop,
)

/**
 * 성경 본문(말씀 블럭) 및 부록 예전 전용 Noto Serif 타이포그래피
 */
@Immutable
data class HandadeulScriptureTypography(
    val scriptureTitle: TextStyle,
    val scriptureBody: TextStyle,
    val scriptureSecondary: TextStyle,
    val verseNumber: TextStyle,
)

fun handadeulScriptureTypography(
    uiFontFamily: FontFamily = FontFamily.SansSerif,
    scriptureFontFamily: FontFamily = FontFamily.Serif,
): HandadeulScriptureTypography = HandadeulScriptureTypography(
    scriptureTitle = TextStyle(
        fontFamily = scriptureFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.05).em,
    ),
    scriptureBody = TextStyle(
        fontFamily = scriptureFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.6.sp,
        letterSpacing = (-0.05).em,
    ),
    scriptureSecondary = TextStyle(
        fontFamily = scriptureFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.4.sp,
        letterSpacing = (-0.05).em,
    ),
    verseNumber = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.6.sp,
        letterSpacing = 0.em,
    ),
)

val LocalHandadeulScriptureTypography = staticCompositionLocalOf {
    handadeulScriptureTypography()
}

/**
 * Pretendard 기반 UI 타이포그래피 빌더
 * Compose Resources 연결 시 uiFontFamily에 Pretendard FontFamily를 주입하십시오.
 */
fun handadeulTypography(
    uiFontFamily: FontFamily = FontFamily.SansSerif,
): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.05).em,
    ),
    headlineMedium = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 33.6.sp,
        letterSpacing = 0.em,
    ),
    headlineSmall = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.em,
    ),
    titleLarge = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.em,
    ),
    titleMedium = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 21.6.sp,
        letterSpacing = 0.em,
    ),
    bodyLarge = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.em,
    ),
    bodyMedium = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 14.sp,
        lineHeight = 20.3.sp,
        letterSpacing = 0.em,
    ),
    labelLarge = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 16.8.sp,
        letterSpacing = 0.em,
    ),
    labelSmall = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 14.4.sp,
        letterSpacing = 0.em,
    ),
)

/**
 * 성경 본문 스크립트 유형 (한국어 / 라틴·키릴[몽골어·영어 등] / CJK[중국어 언어팩 확장])
 */
enum class HandadeulScriptType {
    HANGUL,
    LATIN_CYRILLIC,
    CJK,
}

/**
 * UI 전용 Pretendard FontFamily (Light 300, Regular 400, Medium 500, Bold 700)
 */
@Composable
fun rememberHandadeulUiFontFamily(): FontFamily = FontFamily(
    Font(resource = Res.font.pretendard_light, weight = FontWeight.Light),
    Font(resource = Res.font.pretendard_regular, weight = FontWeight.Normal),
    Font(resource = Res.font.pretendard_medium, weight = FontWeight.Medium),
    Font(resource = Res.font.pretendard_bold, weight = FontWeight.Bold),
)

/**
 * 성경 본문·부록 예전 전용 Noto Serif FontFamily
 * - HANGUL: noto_serif_kr_regular.ttf
 * - LATIN_CYRILLIC (몽골어 키릴·영어 등): noto_serif_regular.ttf
 * - CJK (중국어 등): Phase 2+ 언어팩 로드 전까지는 noto_serif_kr_regular 폴백
 */
@Composable
fun rememberHandadeulScriptureFontFamily(
    scriptType: HandadeulScriptType = HandadeulScriptType.HANGUL,
): FontFamily = when (scriptType) {
    HandadeulScriptType.HANGUL -> FontFamily(
        Font(resource = Res.font.noto_serif_kr_regular, weight = FontWeight.Normal),
    )
    HandadeulScriptType.LATIN_CYRILLIC -> FontFamily(
        Font(resource = Res.font.noto_serif_regular, weight = FontWeight.Normal),
    )
    HandadeulScriptType.CJK -> FontFamily(
        Font(resource = Res.font.noto_serif_kr_regular, weight = FontWeight.Normal),
    )
}

@Composable
fun HandadeulTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    scriptType: HandadeulScriptType = HandadeulScriptType.HANGUL,
    uiFontFamily: FontFamily = rememberHandadeulUiFontFamily(),
    scriptureFontFamily: FontFamily = rememberHandadeulScriptureFontFamily(scriptType),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) HandadeulDarkColorScheme else HandadeulLightColorScheme
    val extendedColors = if (darkTheme) DarkHandadeulExtendedColors else LightHandadeulExtendedColors
    val typography = handadeulTypography(uiFontFamily = uiFontFamily)
    val scriptureTypography = handadeulScriptureTypography(
        uiFontFamily = uiFontFamily,
        scriptureFontFamily = scriptureFontFamily,
    )

    CompositionLocalProvider(
        LocalHandadeulColors provides extendedColors,
        LocalHandadeulScriptureTypography provides scriptureTypography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = HandadeulShapes,
            content = content,
        )
    }
}

/**
 * 편의 접근자: HandadeulTheme.colors / HandadeulTheme.scriptureTypography
 */
object HandadeulTheme {
    val colors: HandadeulExtendedColors
        @Composable get() = LocalHandadeulColors.current

    val scriptureTypography: HandadeulScriptureTypography
        @Composable get() = LocalHandadeulScriptureTypography.current
}
