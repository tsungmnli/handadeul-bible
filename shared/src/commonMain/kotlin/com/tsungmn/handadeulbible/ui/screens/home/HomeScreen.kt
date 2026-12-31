package com.tsungmn.handadeulbible.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.tsungmn.handadeulbible.domain.model.DailyVerse
import com.tsungmn.handadeulbible.domain.model.HomeDashboardData
import com.tsungmn.handadeulbible.domain.model.HomeShortcutCounts
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.domain.model.ReadingPlanSummary
import com.tsungmn.handadeulbible.domain.model.RecentSermonSummary
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.FiveStepProgressBar
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonCard
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonLine
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.LocalBottomChromeInset
import com.tsungmn.handadeulbible.ui.components.LocalMiniPlayerInset
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.handadeulPressScale
import com.tsungmn.handadeulbible.ui.theme.rememberHandadeulScriptureFontFamily
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_edit
import handadeul_bible.shared.generated.resources.ic_history_2
import handadeul_bible.shared.generated.resources.ic_import_contacts
import handadeul_bible.shared.generated.resources.ic_mic
import handadeul_bible.shared.generated.resources.ic_share
import handadeul_bible.shared.generated.resources.ic_tune
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

/**
 * 한다들성경 홈 화면 (한다들성경.fig `홈 - 녹음`, `홈 - 통독`, `홈 - 녹음 후` 충실 재현 + UX 개선)
 * - 오늘의 말씀: 카드 박스 없는 에디토리얼 레이아웃 (캔버스 위 직접 배치, Noto Serif)
 * - 통독 목표 배너: primaryContainer(#DEDAFE / #383A73) 무테두리 카드 + 흰색 필 CTA
 * - 설교 말씀 녹음하기: 50dp 원형 #F76E6E 마이크 버튼(1탭 즉시 진입) + 최근 설교 요약 슬롯
 * - 성경 바로가기: 검색기록 · 메모 · 북마크 · 부록 4종 퀵액세스
 */
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    scriptureScale: Float,
    onOpenSettings: () -> Unit,
    onOpenDailyVerse: (DailyVerse) -> Unit,
    onShareDailyVerse: (DailyVerse) -> Unit = {},
    onOpenReadingPlan: () -> Unit,
    onStartRecording: () -> Unit,
    onOpenRecentSermon: (String) -> Unit,
    onOpenSearchHistory: () -> Unit,
    onOpenMemos: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenAppendix: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HandadeulTopBar(
            title = "한다들",
            tintedBackground = true,
            actions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_tune),
                        contentDescription = "환경설정",
                        modifier = Modifier.size(HandadeulSizes.iconChrome),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            },
        )

        val miniPlayerInset = LocalMiniPlayerInset.current
        val bottomChromeInset = LocalBottomChromeInset.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .horizontalSafeDrawingPadding(),
        ) {
            val isWideLayout = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = bottomChromeInset + HandadeulSpacing.xl + navBarBottom + miniPlayerInset),
            ) {
                AdaptiveContentContainer(maxWidth = HandadeulSizes.dashboardMaxWidth) {
                    when (uiState) {
                        is HomeUiState.Loading -> HomeLoadingContent()
                        is HomeUiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = HandadeulSpacing.screenHorizontal,
                                        vertical = HandadeulSpacing.xl,
                                    ),
                            ) {
                                HandadeulErrorState(
                                    title = "홈 화면을 불러오지 못했어요",
                                    description = uiState.message,
                                    onRetry = onRetry,
                                )
                            }
                        }
                        is HomeUiState.Success -> {
                            val data = uiState.data
                            if (isWideLayout) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = HandadeulSpacing.screenHorizontal,
                                            vertical = HandadeulSpacing.md,
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                                    ) {
                                        DailyVerseEditorialSection(
                                            dailyVerse = data.dailyVerse,
                                            scriptureScale = scriptureScale,
                                            onOpenVerse = { onOpenDailyVerse(data.dailyVerse) },
                                            onShareVerse = { onShareDailyVerse(data.dailyVerse) },
                                            horizontalPadding = HandadeulSpacing.xs,
                                        )
                                        HomeBibleShortcutsCard(
                                            counts = data.shortcutCounts,
                                            onOpenSearchHistory = onOpenSearchHistory,
                                            onOpenMemos = onOpenMemos,
                                            onOpenBookmarks = onOpenBookmarks,
                                            onOpenAppendix = onOpenAppendix,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                    ) {
                                        HomeReadingPlanBanner(
                                            readingPlan = data.readingPlan,
                                            onClick = onOpenReadingPlan,
                                        )
                                        HomeRecordingCard(
                                            recentSermon = data.recentSermon,
                                            onStartRecording = onStartRecording,
                                            onOpenRecentSermon = onOpenRecentSermon,
                                        )
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(HandadeulSpacing.md))
                                    DailyVerseEditorialSection(
                                        dailyVerse = data.dailyVerse,
                                        scriptureScale = scriptureScale,
                                        onOpenVerse = { onOpenDailyVerse(data.dailyVerse) },
                                        onShareVerse = { onShareDailyVerse(data.dailyVerse) },
                                    )
                                    Spacer(modifier = Modifier.height(HandadeulSizes.homeSectionGap))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = HandadeulSpacing.screenHorizontal),
                                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                    ) {
                                        HomeReadingPlanBanner(
                                            readingPlan = data.readingPlan,
                                            onClick = onOpenReadingPlan,
                                        )
                                        HomeRecordingCard(
                                            recentSermon = data.recentSermon,
                                            onStartRecording = onStartRecording,
                                            onOpenRecentSermon = onOpenRecentSermon,
                                        )
                                        HomeBibleShortcutsCard(
                                            counts = data.shortcutCounts,
                                            onOpenSearchHistory = onOpenSearchHistory,
                                            onOpenMemos = onOpenMemos,
                                            onOpenBookmarks = onOpenBookmarks,
                                            onOpenAppendix = onOpenAppendix,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Figma `Frame 54`: 카드 박스와 보더 없이 캔버스 위에 직접 올린 에디토리얼 오늘의 말씀
 */
@Composable
private fun DailyVerseEditorialSection(
    dailyVerse: DailyVerse,
    scriptureScale: Float,
    onOpenVerse: () -> Unit,
    onShareVerse: () -> Unit = {},
    horizontalPadding: Dp = HandadeulSpacing.overlayHorizontal,
) {
    val scriptType = when (dailyVerse.languageCode) {
        "mn", "en" -> HandadeulScriptType.LATIN_CYRILLIC
        "ja", "zh-Hans", "zh-Hant" -> HandadeulScriptType.CJK
        else -> HandadeulScriptType.HANGUL
    }
    val scriptureFont = rememberHandadeulScriptureFontFamily(scriptType)
    val baseStyle = HandadeulTheme.scriptureTypography.scriptureBody
    val safeScale = scriptureScale.coerceIn(0.9f, 1.6f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        Text(
            text = "오늘의 말씀",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = dailyVerse.text,
            style = baseStyle.copy(
                fontFamily = scriptureFont,
                fontSize = baseStyle.fontSize * safeScale,
                lineHeight = baseStyle.lineHeight * safeScale,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dailyVerse.formattedReference,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
            ) {
                IconButton(
                    onClick = onShareVerse,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_share),
                        contentDescription = "오늘의 말씀 카드 공유",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val openVerseInteractionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .handadeulPressScale(interactionSource = openVerseInteractionSource)
                        .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                        .clip(RoundedCornerShape(HandadeulRadii.sm))
                        .clickable(
                            interactionSource = openVerseInteractionSource,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = onOpenVerse,
                        )
                        .padding(horizontal = HandadeulSpacing.xs),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = "말씀 보러 가기 →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Figma `Group 89`: primaryContainer(#DEDAFE / #383A73) 무테두리 통독 목표 배너
 */
@Composable
private fun HomeReadingPlanBanner(
    readingPlan: ReadingPlanSummary?,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .handadeulPressScale(
                interactionSource = interactionSource,
                targetScale = HandadeulMotion.PressScaleSubtle,
            )
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.homeBannerMinHeight),
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = colorScheme.primaryContainer,
        contentColor = colorScheme.onPrimaryContainer,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            if (readingPlan == null) {
                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                    Text(
                        text = "설정한 통독 목표가 아직 없어요",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "계획 세우고 함께 성경 통독해요!",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onPrimaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(HandadeulSpacing.xxs))
                HomePillBadge(text = "통독 도전할게요")
            } else {
                val percent = (readingPlan.progressFraction * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "진행 중인 통독 목표",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    )
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.primary,
                    )
                }
                Text(
                    text = readingPlan.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                FiveStepProgressBar(
                    currentStep = readingPlan.completedChapters,
                    totalSteps = readingPlan.targetChapters.coerceAtLeast(1),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${readingPlan.completedChapters} / ${readingPlan.targetChapters}장 완료",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    )
                    HomePillBadge(text = "오늘 분량 읽기")
                }
            }
        }
    }
}

@Composable
private fun HomePillBadge(text: String) {
    Surface(
        shape = HandadeulRadii.Chip,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.primary,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.homeCompactPillHeight),
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = HandadeulSpacing.md,
                vertical = HandadeulSpacing.xs,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Figma `Frame 58`: 설교 말씀 녹음하기 카드 (50dp 원형 #F76E6E 마이크 버튼 + 최근 녹음 슬롯)
 */
@Composable
private fun HomeRecordingCard(
    recentSermon: RecentSermonSummary?,
    onStartRecording: () -> Unit,
    onOpenRecentSermon: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val cardBorder = if (colorScheme.background.luminance() < 0.5f) {
        BorderStroke(HandadeulBorders.defaultWidth, extendedColors.divider)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = colorScheme.surface,
        border = cardBorder,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = HandadeulSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    Text(
                        text = "설교 말씀을 쉽게 정리해드려요",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "설교 말씀 녹음하기",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val micInteractionSource = remember { MutableInteractionSource() }
                Surface(
                    onClick = onStartRecording,
                    interactionSource = micInteractionSource,
                    shape = CircleShape,
                    color = extendedColors.recordingAccent,
                    contentColor = colorScheme.onError,
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                    modifier = Modifier
                        .handadeulPressScale(interactionSource = micInteractionSource)
                        .size(HandadeulSizes.homeMicButtonSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_mic),
                            contentDescription = "설교 말씀 즉시 녹음하기",
                            modifier = Modifier.size(HandadeulSizes.homeMicIconSize),
                            tint = colorScheme.onError,
                        )
                    }
                }
            }

            if (recentSermon != null) {
                val sermonInteractionSource = remember { MutableInteractionSource() }
                Surface(
                    onClick = { onOpenRecentSermon(recentSermon.id) },
                    interactionSource = sermonInteractionSource,
                    modifier = Modifier
                        .handadeulPressScale(
                            interactionSource = sermonInteractionSource,
                            targetScale = HandadeulMotion.PressScaleSubtle,
                        )
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(HandadeulRadii.md),
                    color = colorScheme.surface,
                    border = BorderStroke(HandadeulBorders.defaultWidth, extendedColors.divider),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HandadeulSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    ) {
                        Text(
                            text = "최근 녹음",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textMuted,
                        )
                        Text(
                            text = recentSermon.title,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = listOfNotNull(recentSermon.speaker, worshipTypeLabel(recentSermon.worshipType))
                                    .joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = extendedColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "자세히 보러 가기 →",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Figma `Frame 59`: 성경 바로가기 카드 (검색기록 · 메모 · 북마크 · 부록)
 */
@Composable
private fun HomeBibleShortcutsCard(
    counts: HomeShortcutCounts,
    onOpenSearchHistory: () -> Unit,
    onOpenMemos: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenAppendix: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardBorder = if (colorScheme.background.luminance() < 0.5f) {
        BorderStroke(HandadeulBorders.defaultWidth, HandadeulTheme.colors.divider)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = colorScheme.surface,
        border = cardBorder,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                Text(
                    text = "성경 바로가기",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = colorScheme.onSurface,
                )
                Text(
                    text = "성경에 남긴 흔적을 빠르게 찾아드려요",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                ShortcutIconItem(
                    iconRes = Res.drawable.ic_history_2,
                    label = "검색기록",
                    onClick = onOpenSearchHistory,
                    modifier = Modifier.weight(1f),
                )
                ShortcutIconItem(
                    iconRes = Res.drawable.ic_edit,
                    label = "메모",
                    count = counts.memoCount,
                    onClick = onOpenMemos,
                    modifier = Modifier.weight(1f),
                )
                ShortcutIconItem(
                    iconRes = Res.drawable.ic_bookmark,
                    label = "북마크",
                    count = counts.bookmarkCount,
                    onClick = onOpenBookmarks,
                    modifier = Modifier.weight(1f),
                )
                ShortcutIconItem(
                    iconRes = Res.drawable.ic_import_contacts,
                    label = "부록",
                    onClick = onOpenAppendix,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ShortcutIconItem(
    iconRes: DrawableResource,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 0,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .handadeulPressScale(interactionSource = interactionSource)
            .widthIn(min = HandadeulSizes.homeShortcutItemWidth)
            .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
            .clip(RoundedCornerShape(HandadeulRadii.md))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = HandadeulSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            modifier = Modifier.size(HandadeulSizes.iconChrome),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = if (count > 0) "$label $count" else label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeLoadingContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HandadeulSpacing.screenHorizontal, vertical = HandadeulSpacing.md),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = HandadeulSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            HandadeulSkeletonLine(pulseAlpha = 0.25f, widthFraction = 0.35f, height = HandadeulSizes.skeletonLineTitle)
            HandadeulSkeletonLine(pulseAlpha = 0.22f, widthFraction = 0.95f)
            HandadeulSkeletonLine(pulseAlpha = 0.22f, widthFraction = 0.72f)
        }
        Spacer(modifier = Modifier.height(HandadeulSpacing.xs))
        HandadeulSkeletonCard(height = HandadeulSizes.homeBannerMinHeight, shape = RoundedCornerShape(HandadeulRadii.lg))
        HandadeulSkeletonCard()
        HandadeulSkeletonCard()
    }
}

private fun worshipTypeLabel(code: String): String = WorshipType.fromCode(code).label

private fun previewHomeData(
    withPlan: Boolean = false,
    withSermon: Boolean = false,
    mongolian: Boolean = false,
) = HomeDashboardData(
    dailyVerse = if (mongolian) {
        DailyVerse(
            translationId = "mn_mbs",
            languageCode = "mn",
            bookId = 20,
            bookName = "Сургаалт үгс",
            shortBookName = "Сур",
            chapter = 16,
            verse = 9,
            text = "Хүн зүрхэндээ өөрийн замыг төлөвлөвч, Түүний алхмыг ЭЗЭН чиглүүлдэг.",
        )
    } else {
        DailyVerse(
            translationId = "ko_krv",
            languageCode = "ko",
            bookId = 20,
            bookName = "잠언",
            shortBookName = "잠",
            chapter = 16,
            verse = 9,
            text = "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라",
        )
    },
    readingPlan = if (withPlan) {
        ReadingPlanSummary(
            id = "plan_1",
            title = "1년 1독",
            dailyChapters = 4,
            completedChapters = 42,
            targetChapters = 1189,
            startDate = "2026-01-01",
            endDate = "2026-12-31",
        )
    } else null,
    recentSermon = if (withSermon) {
        RecentSermonSummary(
            id = "sermon_1",
            title = "광야에서도 인도하시는 은혜",
            speaker = "담임목사님",
            worshipType = "SUNDAY",
            recordedAtEpochMs = 0L,
        )
    } else null,
    shortcutCounts = if (withSermon) HomeShortcutCounts(bookmarkCount = 7, memoCount = 3) else HomeShortcutCounts(),
)

@Preview
@Composable
private fun HomeScreenLightEmptyPreview() {
    HandadeulTheme(darkTheme = false) {
        HomeScreen(
            uiState = HomeUiState.Success(previewHomeData()),
            scriptureScale = 1.0f,
            onOpenSettings = {},
            onOpenDailyVerse = {},
            onOpenReadingPlan = {},
            onStartRecording = {},
            onOpenRecentSermon = {},
            onOpenSearchHistory = {},
            onOpenMemos = {},
            onOpenBookmarks = {},
            onOpenAppendix = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun HomeScreenLightActivePreview() {
    HandadeulTheme(darkTheme = false) {
        HomeScreen(
            uiState = HomeUiState.Success(previewHomeData(withPlan = true, withSermon = true)),
            scriptureScale = 1.0f,
            onOpenSettings = {},
            onOpenDailyVerse = {},
            onOpenReadingPlan = {},
            onStartRecording = {},
            onOpenRecentSermon = {},
            onOpenSearchHistory = {},
            onOpenMemos = {},
            onOpenBookmarks = {},
            onOpenAppendix = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun HomeScreenDarkWorshipMongolianPreview() {
    HandadeulTheme(darkTheme = true) {
        HomeScreen(
            uiState = HomeUiState.Success(previewHomeData(withPlan = true, withSermon = true, mongolian = true)),
            scriptureScale = 1.15f,
            onOpenSettings = {},
            onOpenDailyVerse = {},
            onOpenReadingPlan = {},
            onStartRecording = {},
            onOpenRecentSermon = {},
            onOpenSearchHistory = {},
            onOpenMemos = {},
            onOpenBookmarks = {},
            onOpenAppendix = {},
            onRetry = {},
        )
    }
}
