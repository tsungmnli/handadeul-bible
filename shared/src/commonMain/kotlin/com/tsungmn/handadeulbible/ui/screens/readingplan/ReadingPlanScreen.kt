package com.tsungmn.handadeulbible.ui.screens.readingplan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.BookReadingProgressItem
import com.tsungmn.handadeulbible.domain.model.ReadingPlanPreset
import com.tsungmn.handadeulbible.domain.model.ReadingPlanRecord
import com.tsungmn.handadeulbible.domain.model.TodayReadingChapterItem
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.FiveStepProgressBar
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSheetActionRow
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonCard
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.LongCheckboxItem
import com.tsungmn.handadeulbible.ui.components.LongRadioItem
import com.tsungmn.handadeulbible.ui.components.ReadingPlanCard
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_alarm
import handadeul_bible.shared.generated.resources.ic_check_small
import handadeul_bible.shared.generated.resources.ic_chevron_right
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_more_vert
import handadeul_bible.shared.generated.resources.ic_swap_horiz
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

private val ALARM_TIME_PRESETS = listOf("06:30", "07:00", "08:00", "12:00", "21:00", "22:00")
private val ALARM_TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

/**
 * 성경 통독 메인 전체 페이지 (Phase 3.1 & 3.2)
 * - 미설정(Empty): 추천 프리셋 1탭 즉시 시작 + '직접 계획 만들기' 3단계 마법사 진입
 * - 진행중(Success): 진행률 히어로 카드, 오늘 읽을 분량(체크/성경 열기), 권별 진행 카드
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingPlanScreen(
    uiState: ReadingPlanUiState,
    onNavigateBack: () -> Unit,
    onStartPreset: (ReadingPlanPreset) -> Unit,
    onOpenWizard: () -> Unit,
    onToggleChapterCompleted: (bookId: Int, chapter: Int) -> Unit,
    onOpenChapterInBible: (bookId: Int, chapter: Int) -> Unit,
    onUpdateAlarm: (enabled: Boolean, timeHHmm: String?) -> Unit,
    onSwitchPlan: (String) -> Unit = {},
    onDeleteActivePlan: () -> Unit,
    onClearSnackbar: () -> Unit = {},
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    var showMoreMenu by remember { mutableStateOf(false) }
    var showAlarmSheet by remember { mutableStateOf(false) }
    var showDeleteSheet by remember { mutableStateOf(false) }
    var showSwitchSheet by remember { mutableStateOf(false) }

    PlatformBackHandler(enabled = true) {
        when {
            showAlarmSheet -> showAlarmSheet = false
            showDeleteSheet -> showDeleteSheet = false
            showSwitchSheet -> showSwitchSheet = false
            showMoreMenu -> showMoreMenu = false
            else -> onNavigateBack()
        }
    }

    val successContent = (uiState as? ReadingPlanUiState.Success)?.content
    val activeData = successContent?.activePlan
    val allPlans = successContent?.allPlans.orEmpty()
    val snackbarMessage = successContent?.snackbarMessage

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            delay(2000L)
            onClearSnackbar()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .navigationBarsPadding(),
    ) {
    Column(modifier = Modifier.fillMaxSize()) {
        HandadeulTopBar(
            title = "성경 통독",
            onNavigateBack = onNavigateBack,
            actions = {
                if (activeData != null) {
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_more_vert),
                                contentDescription = "통독 메뉴",
                                modifier = Modifier.size(HandadeulSizes.iconDefault),
                                tint = colorScheme.onBackground,
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            containerColor = colorScheme.surface,
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "알림 설정",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colorScheme.onSurface,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_alarm),
                                        contentDescription = null,
                                        modifier = Modifier.size(HandadeulSizes.iconInline),
                                        tint = colorScheme.onSurfaceVariant,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showAlarmSheet = true
                                },
                            )
                            if (allPlans.size > 1) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "계획 전환",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = colorScheme.onSurface,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_swap_horiz),
                                            contentDescription = null,
                                            modifier = Modifier.size(HandadeulSizes.iconInline),
                                            tint = colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showSwitchSheet = true
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "새 계획 만들기",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colorScheme.onSurface,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_add),
                                        contentDescription = null,
                                        modifier = Modifier.size(HandadeulSizes.iconInline),
                                        tint = colorScheme.onSurfaceVariant,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenWizard()
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "계획 삭제",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colorScheme.error,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_delete_forever),
                                        contentDescription = null,
                                        modifier = Modifier.size(HandadeulSizes.iconInline),
                                        tint = colorScheme.error,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showDeleteSheet = true
                                },
                            )
                        }
                    }
                }
            },
        )

        when (uiState) {
            is ReadingPlanUiState.Loading -> {
                AdaptiveContentContainer(
                    maxWidth = HandadeulSizes.dashboardMaxWidth,
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalSafeDrawingPadding(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HandadeulSpacing.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        repeat(3) { HandadeulSkeletonCard() }
                    }
                }
            }

            is ReadingPlanUiState.Error -> {
                AdaptiveContentContainer(
                    maxWidth = HandadeulSizes.dashboardMaxWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalSafeDrawingPadding(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HandadeulSpacing.screenHorizontal),
                    ) {
                        HandadeulErrorState(
                            title = "통독 정보를 불러오지 못했어요",
                            description = uiState.message,
                            onRetry = onRetry,
                        )
                    }
                }
            }

            is ReadingPlanUiState.Success -> {
                val active = uiState.content.activePlan
                if (active == null) {
                    ReadingPlanEmptyPresetContent(
                        onStartPreset = onStartPreset,
                        onOpenWizard = onOpenWizard,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    ReadingPlanActiveContent(
                        data = active,
                        onToggleChapterCompleted = onToggleChapterCompleted,
                        onOpenChapterInBible = onOpenChapterInBible,
                        onOpenAlarmSheet = { showAlarmSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showAlarmSheet && activeData != null) {
        var alarmEnabled by remember(activeData.plan.id) { mutableStateOf(activeData.plan.alarmEnabled) }
        var alarmTime by remember(activeData.plan.id) {
            mutableStateOf(activeData.plan.alarmTime ?: "07:00")
        }
        HandadeulBottomSheet(
            onDismissRequest = { showAlarmSheet = false },
            isFormSheet = true,
            iconRes = Res.drawable.ic_alarm,
            iconTint = colorScheme.primary,
            title = "통독 알림 설정",
        ) {
            LongCheckboxItem(
                text = "매일 통독 알림 받기",
                checked = alarmEnabled,
                onCheckedChange = { alarmEnabled = it },
            )
            if (alarmEnabled) {
                val isAlarmTimeValid = ALARM_TIME_REGEX.matches(alarmTime.trim())
                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                    Text(
                        text = "빠른 시간 선택",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant,
                    )
                    CompositionLocalProvider(
                        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                    ) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items(
                                items = ALARM_TIME_PRESETS,
                                key = { it },
                                contentType = { "alarm_preset" },
                            ) { preset ->
                                ClipChip(
                                    text = preset,
                                    selected = alarmTime == preset,
                                    onClick = { alarmTime = preset },
                                )
                            }
                        }
                    }
                    HandadeulTextField(
                        value = alarmTime,
                        onValueChange = { alarmTime = it },
                        label = "알림 시간 (HH:mm)",
                        placeholder = "07:00",
                        isError = !isAlarmTimeValid,
                        supportingText = if (!isAlarmTimeValid) {
                            "00:00~23:59 형식으로 입력해 주세요."
                        } else {
                            null
                        },
                        singleLine = true,
                        compact = true,
                    )
                }
            }
            val isConfirmValid = !alarmEnabled || ALARM_TIME_REGEX.matches(alarmTime.trim())
            HandadeulSheetActionRow(
                cancelText = "취소",
                confirmText = "저장",
                confirmEnabled = isConfirmValid,
                onCancel = { showAlarmSheet = false },
                onConfirm = {
                    showAlarmSheet = false
                    onUpdateAlarm(alarmEnabled, alarmTime)
                },
            )
        }
    }

    if (showSwitchSheet && allPlans.size > 1) {
        HandadeulBottomSheet(
            onDismissRequest = { showSwitchSheet = false },
            isFormSheet = true,
            iconRes = Res.drawable.ic_swap_horiz,
            iconTint = colorScheme.primary,
            title = "통독 계획 전환",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                allPlans.forEach { plan ->
                    LongRadioItem(
                        text = "${plan.title} · 하루 ${plan.dailyChapters}장",
                        selected = plan.isActive,
                        onClick = {
                            showSwitchSheet = false
                            if (!plan.isActive) onSwitchPlan(plan.id)
                        },
                    )
                }
            }
        }
    }

    if (showDeleteSheet && activeData != null) {
        HandadeulBottomSheet(
            onDismissRequest = { showDeleteSheet = false },
            isFormSheet = true,
            iconRes = Res.drawable.ic_delete_forever,
            iconTint = colorScheme.error,
            title = "통독 계획을 삭제할까요?",
        ) {
            Text(
                text = "${activeData.plan.title} 진행 기록이 함께 삭제되며 되돌릴 수 없어요.",
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurfaceVariant,
            )
            HandadeulSheetActionRow(
                cancelText = "취소",
                confirmText = "삭제",
                isDestructive = true,
                onCancel = { showDeleteSheet = false },
                onConfirm = {
                    showDeleteSheet = false
                    onDeleteActivePlan()
                },
            )
        }
    }

        HandadeulToastHost(
            toast = snackbarMessage?.let { HandadeulToastData(message = it) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(HandadeulSpacing.md),
        )
    }
}

@Composable
private fun ReadingPlanEmptyPresetContent(
    onStartPreset: (ReadingPlanPreset) -> Unit,
    onOpenWizard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .horizontalSafeDrawingPadding(),
    ) {
        val isWideLayout = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            AdaptiveContentContainer(maxWidth = HandadeulSizes.dashboardMaxWidth) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = HandadeulSpacing.screenHorizontal,
                            vertical = HandadeulSpacing.md,
                        ),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                        Text(
                            text = "설정한 통독 목표가 아직 없어요",
                            style = MaterialTheme.typography.titleLarge,
                            color = colorScheme.onBackground,
                        )
                        Text(
                            text = "추천 계획 중 하나를 탭해 바로 시작하거나, 나만의 범위와 기간으로 직접 만들어 보세요.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = extendedColors.textMuted,
                        )
                    }

                    if (isWideLayout) {
                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                            ReadingPlanPreset.PRESETS.chunked(2).forEach { rowPresets ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                ) {
                                    rowPresets.forEach { preset ->
                                        ReadingPlanCard(
                                            title = preset.title,
                                            subtitle = preset.subtitle,
                                            badgeText = preset.badgeText,
                                            selected = false,
                                            onClick = { onStartPreset(preset) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (rowPresets.size < 2) {
                                        Box(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                            ReadingPlanPreset.PRESETS.forEach { preset ->
                                ReadingPlanCard(
                                    title = preset.title,
                                    subtitle = preset.subtitle,
                                    badgeText = preset.badgeText,
                                    selected = false,
                                    onClick = { onStartPreset(preset) },
                                )
                            }
                        }
                    }

                    HandadeulButton(
                        text = "직접 계획 만들기",
                        onClick = onOpenWizard,
                        variant = HandadeulButtonVariant.Default,
                        compactShape = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingPlanActiveContent(
    data: ReadingPlanActiveViewData,
    onToggleChapterCompleted: (bookId: Int, chapter: Int) -> Unit,
    onOpenChapterInBible: (bookId: Int, chapter: Int) -> Unit,
    onOpenAlarmSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .horizontalSafeDrawingPadding(),
    ) {
        val isWideLayout = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            AdaptiveContentContainer(maxWidth = HandadeulSizes.dashboardMaxWidth) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = HandadeulSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                ) {
                    if (isWideLayout) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HandadeulSpacing.screenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                            verticalAlignment = Alignment.Top,
                        ) {
                            ReadingPlanProgressHeroCard(
                                data = data,
                                onOpenChapterInBible = onOpenChapterInBible,
                                onOpenAlarmSheet = onOpenAlarmSheet,
                                modifier = Modifier.weight(0.45f),
                            )
                            ReadingPlanTodayChaptersSection(
                                data = data,
                                onToggleChapterCompleted = onToggleChapterCompleted,
                                onOpenChapterInBible = onOpenChapterInBible,
                                modifier = Modifier.weight(0.55f),
                            )
                        }
                    } else {
                        ReadingPlanProgressHeroCard(
                            data = data,
                            onOpenChapterInBible = onOpenChapterInBible,
                            onOpenAlarmSheet = onOpenAlarmSheet,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HandadeulSpacing.screenHorizontal),
                        )
                        ReadingPlanTodayChaptersSection(
                            data = data,
                            onToggleChapterCompleted = onToggleChapterCompleted,
                            onOpenChapterInBible = onOpenChapterInBible,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HandadeulSpacing.screenHorizontal),
                        )
                    }

                    // 3. 성경 권별 진행률
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        Text(
                            text = "성경 권별 진행",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = HandadeulSpacing.screenHorizontal),
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = HandadeulSpacing.screenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                        ) {
                            items(
                                items = data.bookProgress,
                                key = { it.bookId },
                                contentType = { "book_progress" },
                            ) { book ->
                                Surface(
                                    onClick = {
                                        onOpenChapterInBible(book.bookId, book.nextUnreadChapter ?: 1)
                                    },
                                    modifier = Modifier.width(HandadeulSizes.readingPlanBookCardWidth),
                                    shape = RoundedCornerShape(HandadeulRadii.md),
                                    color = colorScheme.surface,
                                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                                    tonalElevation = HandadeulElevation.flat,
                                    shadowElevation = HandadeulElevation.flat,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(HandadeulSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                    ) {
                                        Text(
                                            text = book.bookName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${book.completedChapters}/${book.totalChapters}장",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Normal,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = extendedColors.textMuted,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(HandadeulSizes.progressBarHeight)
                                                .clip(HandadeulRadii.ProgressTrack)
                                                .background(extendedColors.progressTrack),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(book.progressFraction)
                                                    .fillMaxHeight()
                                                    .clip(HandadeulRadii.ProgressTrack)
                                                    .background(colorScheme.primary),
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
}

@Composable
private fun ReadingPlanProgressHeroCard(
    data: ReadingPlanActiveViewData,
    onOpenChapterInBible: (bookId: Int, chapter: Int) -> Unit,
    onOpenAlarmSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val percent = (data.progressFraction * 100f).toInt()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = colorScheme.surface,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier.padding(HandadeulSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = data.plan.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colorScheme.primary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                FiveStepProgressBar(
                    currentStep = data.completedCount,
                    totalSteps = data.totalChapters.coerceAtLeast(1),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${data.completedCount} / ${data.totalChapters}장 완료",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "하루 ${data.plan.dailyChapters}장 · ~${data.plan.endDate}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum",
                        ),
                        color = extendedColors.textMuted,
                    )
                }
            }

            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        onClick = onOpenAlarmSheet,
                        shape = HandadeulRadii.Chip,
                        color = extendedColors.surfaceSubtle,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.sm,
                                vertical = HandadeulSpacing.xxs,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_alarm),
                                contentDescription = null,
                                modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                tint = if (data.plan.alarmEnabled) colorScheme.primary else extendedColors.textMuted,
                            )
                            Text(
                                text = if (data.plan.alarmEnabled && !data.plan.alarmTime.isNullOrBlank()) {
                                    "알림 ${data.plan.alarmTime}"
                                } else {
                                    "알림 꺼짐"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (data.plan.alarmEnabled) colorScheme.primary else extendedColors.textMuted,
                            )
                        }
                    }

                    val next = data.nextUnread
                    if (next != null) {
                        val nextName = data.bookProgress.firstOrNull { it.bookId == next.bookId }?.bookName ?: "성경"
                        Surface(
                            onClick = { onOpenChapterInBible(next.bookId, next.chapter) },
                            shape = HandadeulRadii.Chip,
                            color = colorScheme.primaryContainer,
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                            modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
                        ) {
                            Box(
                                modifier = Modifier.padding(
                                    horizontal = HandadeulSpacing.sm,
                                    vertical = HandadeulSpacing.xxs,
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                val ctaText = if (data.completedCount == 0) {
                                    "$nextName ${next.chapter}장부터 시작"
                                } else {
                                    "$nextName ${next.chapter}장 이어 읽기"
                                }
                                Text(
                                    text = ctaText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingPlanTodayChaptersSection(
    data: ReadingPlanActiveViewData,
    onToggleChapterCompleted: (bookId: Int, chapter: Int) -> Unit,
    onOpenChapterInBible: (bookId: Int, chapter: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "오늘 읽을 분량",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onBackground,
            )
            Text(
                text = "${data.todayCompletedCount} / ${data.todayItems.size}",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = colorScheme.primary,
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(HandadeulRadii.lg),
            color = colorScheme.surface,
            border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
        ) {
            if (data.todayItems.isEmpty()) {
                Text(
                    text = "계획의 모든 장을 완독했어요! 정말 축하합니다.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.primary,
                    modifier = Modifier.padding(HandadeulSpacing.lg),
                )
            } else {
                Column {
                    data.todayItems.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                thickness = HandadeulBorders.defaultWidth,
                                color = extendedColors.divider,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
                                .clickable { onOpenChapterInBible(item.bookId, item.chapter) }
                                .padding(
                                    start = HandadeulSpacing.xs,
                                    end = HandadeulSpacing.md,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(HandadeulSizes.minTouchTarget)
                                    .clip(CircleShape)
                                    .clickable { onToggleChapterCompleted(item.bookId, item.chapter) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (item.isCompleted) colorScheme.primary else colorScheme.surface,
                                    border = if (item.isCompleted) null else {
                                        BorderStroke(HandadeulBorders.selectionCircleWidth, colorScheme.outline)
                                    },
                                    tonalElevation = HandadeulElevation.flat,
                                    shadowElevation = HandadeulElevation.flat,
                                    modifier = Modifier.size(HandadeulSizes.selectionBadgeSize),
                                ) {
                                    if (item.isCompleted) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_check_small),
                                                contentDescription = "읽음 완료 취소",
                                                modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                                tint = colorScheme.onPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "${item.bookName} ${item.chapter}장",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (item.isCompleted) FontWeight.Normal else FontWeight.Medium,
                                ),
                                color = if (item.isCompleted) extendedColors.textMuted else colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                painter = painterResource(Res.drawable.ic_chevron_right),
                                contentDescription = "성경 열기",
                                modifier = Modifier.size(HandadeulSizes.iconInline),
                                tint = extendedColors.textMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun ReadingPlanEmptyLightPreview() {
    HandadeulTheme(darkTheme = false) {
        ReadingPlanScreen(
            uiState = ReadingPlanUiState.Success(ReadingPlanContent()),
            onNavigateBack = {},
            onStartPreset = {},
            onOpenWizard = {},
            onToggleChapterCompleted = { _, _ -> },
            onOpenChapterInBible = { _, _ -> },
            onUpdateAlarm = { _, _ -> },
            onDeleteActivePlan = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun ReadingPlanActiveDarkPreview() {
    val samplePlan = ReadingPlanRecord(
        id = "p1",
        title = "1년 1독",
        presetKey = "year_1",
        bookIds = listOf(1, 2, 19),
        startDate = "2026-01-01",
        endDate = "2026-12-31",
        dailyChapters = 4,
        alarmEnabled = true,
        alarmTime = "07:00",
    )
    HandadeulTheme(darkTheme = true) {
        ReadingPlanScreen(
            uiState = ReadingPlanUiState.Success(
                ReadingPlanContent(
                    activePlan = ReadingPlanActiveViewData(
                        plan = samplePlan,
                        totalChapters = 1189,
                        completedCount = 42,
                        progressFraction = 42f / 1189f,
                        todayItems = listOf(
                            TodayReadingChapterItem(1, "창세기", 1, isCompleted = true),
                            TodayReadingChapterItem(1, "창세기", 2, isCompleted = false),
                            TodayReadingChapterItem(1, "Эхлэл", 3, isCompleted = false),
                        ),
                        todayCompletedCount = 1,
                        bookProgress = listOf(
                            BookReadingProgressItem(1, "창세기", 1, 50, 2),
                            BookReadingProgressItem(2, "출애굽기", 0, 40, 1),
                        ),
                        nextUnread = null,
                    ),
                ),
            ),
            onNavigateBack = {},
            onStartPreset = {},
            onOpenWizard = {},
            onToggleChapterCompleted = { _, _ -> },
            onOpenChapterInBible = { _, _ -> },
            onUpdateAlarm = { _, _ -> },
            onDeleteActivePlan = {},
            onRetry = {},
        )
    }
}
