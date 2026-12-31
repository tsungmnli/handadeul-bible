package com.tsungmn.handadeulbible.ui.screens.readingplan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.database.CanonicalBibleCatalog
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.ReadingPlanCalculator
import com.tsungmn.handadeulbible.domain.model.ReadingPlanScopeOption
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.FiveStepProgressBar
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.LongCheckboxItem
import com.tsungmn.handadeulbible.ui.components.ReadingPlanCard
import com.tsungmn.handadeulbible.ui.components.bottomSystemOrImePadding
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_calendar_clock
import handadeul_bible.shared.generated.resources.ic_chevron_backward
import handadeul_bible.shared.generated.resources.ic_chevron_forward
import handadeul_bible.shared.generated.resources.ic_remove
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import kotlin.time.Clock

private const val WIZARD_TOTAL_STEPS = 3
private val DURATION_PRESETS = listOf(21, 30, 40, 90, 180, 365)
private val DAILY_PRESETS = listOf(1, 2, 3, 4, 5, 10)
private val WIZARD_ALARM_PRESETS = listOf("06:30", "07:00", "08:00", "12:00", "21:00", "22:00")
private val WEEKDAY_LABELS = listOf("일", "월", "화", "수", "목", "금", "토")

private enum class StartDateOption(val label: String) {
    TODAY("오늘 시작"),
    TOMORROW("내일 시작"),
    NEXT_MONDAY("다음 주 월요일"),
    CUSTOM("날짜 선택"),
}

/**
 * 커스텀 성경 통독 3단계 마법사 전체 페이지 (Phase 3.1)
 * - 모달 제로: 날짜 선택(인라인 달력)과 숫자 직접 입력(인라인 스텝퍼 확장)을 모두 제자리에서 펼침
 */
@Composable
fun ReadingPlanWizardScreen(
    availableBooks: List<BibleBookInfo>,
    onNavigateBack: () -> Unit,
    onCreatePlan: (
        title: String,
        bookIds: List<Int>,
        durationDays: Int,
        dailyChapters: Int,
        alarmEnabled: Boolean,
        alarmTime: String?,
        startDateIso: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    var step by remember { mutableIntStateOf(1) }
    var selectedScope by remember { mutableStateOf(ReadingPlanScopeOption.FULL_BIBLE) }
    var customSelectedBooks by remember { mutableStateOf(setOf(1, 2, 19, 20)) }
    var customTestament by remember { mutableStateOf("OT") }

    var planTitle by remember { mutableStateOf("") }
    var useDurationMode by remember { mutableStateOf(true) }
    var durationDays by remember { mutableIntStateOf(90) }
    var dailyChapters by remember { mutableIntStateOf(3) }
    var startDateOption by remember { mutableStateOf(StartDateOption.TODAY) }
    var customStartDate by remember { mutableStateOf<LocalDate?>(null) }
    var isCalendarExpanded by remember { mutableStateOf(false) }

    var alarmEnabled by remember { mutableStateOf(false) }
    var alarmTime by remember { mutableStateOf("07:00") }

    val selectedBookIds = remember(selectedScope, customSelectedBooks) {
        ReadingPlanCalculator.bookIdsForScope(selectedScope, customSelectedBooks)
    }
    val totalChapters = remember(selectedBookIds) {
        ReadingPlanCalculator.totalChapters(selectedBookIds)
    }
    val effectiveDaily = remember(useDurationMode, totalChapters, durationDays, dailyChapters) {
        if (useDurationMode) {
            ReadingPlanCalculator.dailyChaptersForDuration(totalChapters, durationDays)
        } else {
            dailyChapters.coerceAtLeast(1)
        }
    }
    val effectiveDays = remember(useDurationMode, totalChapters, durationDays, dailyChapters) {
        if (useDurationMode) {
            durationDays.coerceAtLeast(1)
        } else {
            ReadingPlanCalculator.durationDaysForDailyChapters(totalChapters, dailyChapters)
        }
    }
    val todayDate = remember {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    }
    val startDate = remember(todayDate, startDateOption, customStartDate) {
        when (startDateOption) {
            StartDateOption.TODAY -> todayDate
            StartDateOption.TOMORROW -> todayDate.plus(DatePeriod(days = 1))
            StartDateOption.NEXT_MONDAY -> nextMondayAfter(todayDate)
            StartDateOption.CUSTOM -> customStartDate ?: todayDate
        }
    }
    val startDateIso = startDate.toString()
    val endDateIso = remember(startDateIso, effectiveDays) {
        ReadingPlanCalculator.computeEndDateIso(startDateIso, effectiveDays)
    }
    val isAlarmTimeValid = remember(alarmEnabled, alarmTime) {
        !alarmEnabled || isValidTimeHHmm(alarmTime)
    }

    val canProceed = when (step) {
        1 -> selectedBookIds.isNotEmpty()
        3 -> isAlarmTimeValid
        else -> true
    }

    PlatformBackHandler(enabled = true) {
        when {
            isCalendarExpanded -> isCalendarExpanded = false
            step > 1 -> step -= 1
            else -> onNavigateBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .bottomSystemOrImePadding(),
    ) {
        HandadeulTopBar(
            title = "통독 계획 만들기",
            onNavigateBack = {
                if (step > 1) step -= 1 else onNavigateBack()
            },
            actions = {
                Text(
                    text = "$step / $WIZARD_TOTAL_STEPS",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = colorScheme.primary,
                    modifier = Modifier.padding(end = HandadeulSpacing.md),
                )
            },
        )

        AdaptiveContentContainer(
            maxWidth = HandadeulSizes.readableMaxWidth,
            modifier = Modifier.horizontalSafeDrawingPadding(),
        ) {
            FiveStepProgressBar(
                currentStep = step,
                totalSteps = WIZARD_TOTAL_STEPS,
                modifier = Modifier.padding(horizontal = HandadeulSpacing.screenHorizontal),
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalSafeDrawingPadding(),
        ) {
            val isWideLayout = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                AdaptiveContentContainer(maxWidth = HandadeulSizes.readableMaxWidth) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = HandadeulSpacing.screenHorizontal,
                                vertical = HandadeulSpacing.md,
                            ),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                    ) {
                        when (step) {
                            1 -> {
                                Text(
                                    text = "어디까지 읽어볼까요?",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colorScheme.onBackground,
                                )
                                if (isWideLayout) {
                                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                        ReadingPlanScopeOption.entries.chunked(2).forEach { rowOptions ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                            ) {
                                                rowOptions.forEach { option ->
                                                    ReadingPlanCard(
                                                        title = option.label,
                                                        subtitle = option.subtitle,
                                                        selected = selectedScope == option,
                                                        onClick = { selectedScope = option },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                if (rowOptions.size < 2) {
                                                    Box(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                        ReadingPlanScopeOption.entries.forEach { option ->
                                            ReadingPlanCard(
                                                title = option.label,
                                                subtitle = option.subtitle,
                                                selected = selectedScope == option,
                                                onClick = { selectedScope = option },
                                            )
                                        }
                                    }
                                }

                    if (selectedScope == ReadingPlanScopeOption.CUSTOM_BOOKS) {
                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                            CompositionLocalProvider(
                                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                        ClipChip(
                                            text = "구약",
                                            selected = customTestament == "OT",
                                            onClick = { customTestament = "OT" },
                                        )
                                        ClipChip(
                                            text = "신약",
                                            selected = customTestament == "NT",
                                            onClick = { customTestament = "NT" },
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                    ) {
                                        Text(
                                            text = "${selectedBookIds.size}권 · ${totalChapters}장",
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            color = colorScheme.primary,
                                        )
                                        if (customSelectedBooks.isNotEmpty()) {
                                            Surface(
                                                onClick = { customSelectedBooks = emptySet() },
                                                shape = HandadeulRadii.Chip,
                                                color = extendedColors.surfaceSubtle,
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
                                                    Text(
                                                        text = "초기화",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = extendedColors.textMuted,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val filteredBooks = remember(availableBooks, customTestament) {
                                availableBooks.filter { it.testament == customTestament }
                            }
                            filteredBooks.chunked(3).forEach { rowBooks ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                ) {
                                    rowBooks.forEach { book ->
                                        val checked = book.bookId in customSelectedBooks
                                        Surface(
                                            onClick = {
                                                customSelectedBooks = if (checked) {
                                                    customSelectedBooks - book.bookId
                                                } else {
                                                    customSelectedBooks + book.bookId
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = HandadeulSizes.bibleBookGridCellMinHeight),
                                            shape = RoundedCornerShape(HandadeulRadii.md),
                                            color = if (checked) colorScheme.primary else colorScheme.surface,
                                            contentColor = if (checked) colorScheme.onPrimary else colorScheme.onSurface,
                                            border = if (checked) null else {
                                                BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
                                            },
                                            tonalElevation = HandadeulElevation.flat,
                                            shadowElevation = HandadeulElevation.flat,
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(HandadeulSpacing.xs),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = book.fullName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    repeat((3 - rowBooks.size).coerceAtLeast(0)) {
                                        Box(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Text(
                        text = "얼마 동안 꾸준히 읽을까요?",
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onBackground,
                    )

                    HandadeulTextField(
                        value = planTitle,
                        onValueChange = { planTitle = it },
                        label = "계획 이름",
                        placeholder = when (selectedScope) {
                            ReadingPlanScopeOption.FULL_BIBLE -> "성경 전체 통독"
                            ReadingPlanScopeOption.OLD_TESTAMENT -> "구약 통독"
                            ReadingPlanScopeOption.NEW_TESTAMENT -> "신약 통독"
                            ReadingPlanScopeOption.GOSPELS -> "사복음서 통독"
                            ReadingPlanScopeOption.CUSTOM_BOOKS -> "나만의 성경 통독"
                        },
                        singleLine = true,
                        compact = true,
                    )

                    // 기간/하루 장 수 세그먼트 + 가로 슬라이드 프리셋 + 인라인 직접 입력 스텝퍼
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        WizardModeSegmentToggle(
                            useDurationMode = useDurationMode,
                            onSelectMode = { nextDuration ->
                                if (nextDuration != useDurationMode) {
                                    if (nextDuration) {
                                        durationDays = effectiveDays
                                    } else {
                                        dailyChapters = effectiveDaily
                                    }
                                    useDurationMode = nextDuration
                                }
                            },
                        )

                        AnimatedContent(
                            targetState = useDurationMode,
                            label = "wizardModeBody",
                            transitionSpec = {
                                val slideDir = if (targetState) -1 else 1
                                (
                                    slideInHorizontally(tween(200)) { fullWidth -> slideDir * (fullWidth / 6) } +
                                        fadeIn(tween(200))
                                    ) togetherWith (
                                    slideOutHorizontally(tween(140)) { fullWidth -> -slideDir * (fullWidth / 6) } +
                                        fadeOut(tween(140))
                                    ) using SizeTransform(clip = false)
                            },
                        ) { isDuration ->
                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                CompositionLocalProvider(
                                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                ) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (isDuration) {
                                            items(
                                                items = DURATION_PRESETS,
                                                key = { "dur_$it" },
                                                contentType = { "duration_preset" },
                                            ) { d ->
                                                ClipChip(
                                                    text = "${d}일",
                                                    selected = durationDays == d,
                                                    onClick = { durationDays = d },
                                                )
                                            }
                                        } else {
                                            items(
                                                items = DAILY_PRESETS,
                                                key = { "day_$it" },
                                                contentType = { "daily_preset" },
                                            ) { ch ->
                                                ClipChip(
                                                    text = "${ch}장",
                                                    selected = dailyChapters == ch,
                                                    onClick = { dailyChapters = ch },
                                                )
                                            }
                                        }
                                    }
                                }

                                WizardNumberStepper(
                                    label = if (isDuration) "목표 기간" else "하루 읽을 분량",
                                    currentValue = if (isDuration) durationDays else dailyChapters,
                                    unitSuffix = if (isDuration) "일" else "장",
                                    maxValue = if (isDuration) 1000 else 50,
                                    onDecrease = {
                                        if (isDuration) {
                                            val stepDelta = if (durationDays <= 30) 1 else 5
                                            durationDays = (durationDays - stepDelta).coerceAtLeast(1)
                                        } else {
                                            dailyChapters = (dailyChapters - 1).coerceAtLeast(1)
                                        }
                                    },
                                    onIncrease = {
                                        if (isDuration) {
                                            val stepDelta = if (durationDays < 30) 1 else 5
                                            durationDays = (durationDays + stepDelta).coerceAtMost(1000)
                                        } else {
                                            dailyChapters = (dailyChapters + 1).coerceAtMost(50)
                                        }
                                    },
                                    onApplyDirectValue = { value ->
                                        if (isDuration) durationDays = value else dailyChapters = value
                                    },
                                )
                            }
                        }
                    }

                    // 시작일 빠른 선택 + 인라인 확장 달력 (모달 없음)
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                        Text(
                            text = "시작일",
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
                                    items = listOf(
                                        StartDateOption.TODAY,
                                        StartDateOption.TOMORROW,
                                        StartDateOption.NEXT_MONDAY,
                                    ),
                                    key = { it.name },
                                    contentType = { "start_date_option" },
                                ) { opt ->
                                    ClipChip(
                                        text = opt.label,
                                        selected = startDateOption == opt && !isCalendarExpanded,
                                        onClick = {
                                            startDateOption = opt
                                            isCalendarExpanded = false
                                        },
                                    )
                                }
                                item(
                                    key = StartDateOption.CUSTOM.name,
                                    contentType = "start_date_custom",
                                ) {
                                    val isCustomActive = startDateOption == StartDateOption.CUSTOM || isCalendarExpanded
                                    val chipLabel = if (startDateOption == StartDateOption.CUSTOM && customStartDate != null) {
                                        customStartDate.toString().replace('-', '.')
                                    } else {
                                        StartDateOption.CUSTOM.label
                                    }
                                    Surface(
                                        onClick = { isCalendarExpanded = !isCalendarExpanded },
                                        shape = HandadeulRadii.Chip,
                                        color = if (isCustomActive) colorScheme.primary else extendedColors.surfaceSubtle,
                                        contentColor = if (isCustomActive) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                        border = if (isCustomActive) null else {
                                            BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
                                        },
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                        modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.homeCompactPillHeight),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = HandadeulSpacing.md,
                                                vertical = HandadeulSpacing.xs,
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_calendar_clock),
                                                contentDescription = null,
                                                modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                                tint = if (isCustomActive) colorScheme.onPrimary else colorScheme.primary,
                                            )
                                            Text(
                                                text = chipLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isCalendarExpanded,
                            enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
                            exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(150)),
                        ) {
                            HandadeulInlineCalendar(
                                selectedDate = startDate,
                                todayDate = todayDate,
                                onSelectDate = { picked ->
                                    customStartDate = picked
                                    startDateOption = StartDateOption.CUSTOM
                                },
                                onDismiss = { isCalendarExpanded = false },
                                modifier = Modifier.padding(top = HandadeulSpacing.xs),
                            )
                        }
                    }

                    // 요약 카드 (외톨이 줄바꿈 제거)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(HandadeulRadii.lg),
                        color = colorScheme.primaryContainer,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Column(
                            modifier = Modifier.padding(HandadeulSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        ) {
                            Text(
                                text = "총 ${totalChapters}장 · 하루 약 ${effectiveDaily}장 · ${effectiveDays}일",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${startDateIso.replace('-', '.')} ~ ${endDateIso.replace('-', '.')} 완독 예정",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                else -> {
                    Text(
                        text = "매일 알림을 받아볼까요?",
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onBackground,
                    )

                    LongCheckboxItem(
                        text = "매일 통독 알림 받기",
                        checked = alarmEnabled,
                        onCheckedChange = { alarmEnabled = it },
                    )

                    if (alarmEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                            CompositionLocalProvider(
                                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                            ) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    items(
                                        items = WIZARD_ALARM_PRESETS,
                                        key = { it },
                                        contentType = { "wizard_alarm_preset" },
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

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(HandadeulRadii.lg),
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
                                text = "최종 요약",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary,
                            )
                            Text(
                                text = planTitle.trim().ifEmpty { selectedScope.label },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = "${selectedBookIds.size}권 · 총 ${totalChapters}장 · 하루 ${effectiveDaily}장 · ${effectiveDays}일",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${startDateIso.replace('-', '.')} ~ ${endDateIso.replace('-', '.')}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = extendedColors.textMuted,
                            )
                            Text(
                                text = if (alarmEnabled && isAlarmTimeValid) "매일 $alarmTime 알림" else "알림 없음",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extendedColors.textMuted,
                            )
                        }
                    }
                }
                        }
                    }
                }
            }
        }

        // 하단 고정 CTA 바
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colorScheme.surface,
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
        ) {
            Column {
                HorizontalDivider(
                    thickness = HandadeulBorders.defaultWidth,
                    color = extendedColors.divider,
                )
                AdaptiveContentContainer(
                    maxWidth = HandadeulSizes.readableMaxWidth,
                    modifier = Modifier.horizontalSafeDrawingPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = HandadeulSpacing.screenHorizontal,
                                vertical = HandadeulSpacing.md,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        if (step > 1) {
                            HandadeulButton(
                                text = "이전",
                                onClick = { step -= 1 },
                                variant = HandadeulButtonVariant.Cancel,
                                compactShape = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        HandadeulButton(
                            text = if (step < WIZARD_TOTAL_STEPS) "다음" else "통독 시작하기",
                            onClick = {
                                if (step < WIZARD_TOTAL_STEPS) {
                                    step += 1
                                } else {
                                    val fallbackTitle = when (selectedScope) {
                                        ReadingPlanScopeOption.FULL_BIBLE -> "성경 전체 통독"
                                        ReadingPlanScopeOption.OLD_TESTAMENT -> "구약 통독"
                                        ReadingPlanScopeOption.NEW_TESTAMENT -> "신약 통독"
                                        ReadingPlanScopeOption.GOSPELS -> "사복음서 통독"
                                        ReadingPlanScopeOption.CUSTOM_BOOKS -> "나만의 성경 통독"
                                    }
                                    onCreatePlan(
                                        planTitle.trim().ifEmpty { fallbackTitle },
                                        selectedBookIds,
                                        effectiveDays,
                                        effectiveDaily,
                                        alarmEnabled,
                                        if (alarmEnabled) alarmTime.trim() else null,
                                        startDateIso,
                                    )
                                }
                            },
                            variant = if (canProceed) HandadeulButtonVariant.Confirm else HandadeulButtonVariant.Disabled,
                            enabled = canProceed,
                            compactShape = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HandadeulInlineCalendar(
    selectedDate: LocalDate,
    todayDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var monthAnchor by remember {
        mutableStateOf(LocalDate(selectedDate.year, selectedDate.month.ordinal + 1, 1))
    }
    LaunchedEffect(selectedDate) {
        monthAnchor = LocalDate(selectedDate.year, selectedDate.month.ordinal + 1, 1)
    }

    val displayedYear = monthAnchor.year
    val displayedMonthNumber = monthAnchor.month.ordinal + 1
    val nextMonthAnchor = remember(monthAnchor) { monthAnchor.plus(DatePeriod(months = 1)) }
    val daysInMonth = remember(monthAnchor, nextMonthAnchor) {
        (nextMonthAnchor.toEpochDays() - monthAnchor.toEpochDays()).toInt()
    }
    val leadingEmptyCount = remember(monthAnchor) {
        when (monthAnchor.dayOfWeek) {
            DayOfWeek.SUNDAY -> 0
            DayOfWeek.MONDAY -> 1
            DayOfWeek.TUESDAY -> 2
            DayOfWeek.WEDNESDAY -> 3
            DayOfWeek.THURSDAY -> 4
            DayOfWeek.FRIDAY -> 5
            DayOfWeek.SATURDAY -> 6
        }
    }
    val trailingEmptyCount = (42 - leadingEmptyCount - daysInMonth).coerceAtLeast(0)
    val calendarCells = remember(leadingEmptyCount, daysInMonth, trailingEmptyCount) {
        List<Int?>(leadingEmptyCount) { null } +
            (1..daysInMonth).toList() +
            List<Int?>(trailingEmptyCount) { null }
    }
    val isTodayMonth = displayedYear == todayDate.year &&
        displayedMonthNumber == todayDate.month.ordinal + 1

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = colorScheme.surface,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier.padding(HandadeulSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            // 중앙 고정 월 헤더 (좌/우 화살표와 무관하게 YYYY년 M월을 정중앙 정렬)
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = { monthAnchor = monthAnchor.minus(DatePeriod(months = 1)) },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_chevron_backward),
                        contentDescription = "이전 달",
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                        tint = colorScheme.onSurface,
                    )
                }

                Text(
                    text = "${displayedYear}년 ${displayedMonthNumber}월",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Center),
                )

                IconButton(
                    onClick = { monthAnchor = nextMonthAnchor },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_chevron_forward),
                        contentDescription = "다음 달",
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                        tint = colorScheme.onSurface,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_LABELS.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                        color = extendedColors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 고정 6주(42칸) 그리드: 달이 바뀌어도 캘린더 높이 흔들림 없음
            calendarCells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    week.forEach { dayNum ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(HandadeulSizes.calendarDayCellSize),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (dayNum != null) {
                                val cellDate = LocalDate(displayedYear, displayedMonthNumber, dayNum)
                                val isSelected = cellDate == selectedDate
                                val isToday = cellDate == todayDate
                                Surface(
                                    onClick = { onSelectDate(cellDate) },
                                    shape = CircleShape,
                                    color = if (isSelected) colorScheme.primary else colorScheme.surface,
                                    contentColor = when {
                                        isSelected -> colorScheme.onPrimary
                                        isToday -> colorScheme.primary
                                        else -> colorScheme.onSurface
                                    },
                                    border = if (!isSelected && isToday) {
                                        BorderStroke(HandadeulBorders.defaultWidth, colorScheme.primary)
                                    } else {
                                        null
                                    },
                                    tonalElevation = HandadeulElevation.flat,
                                    shadowElevation = HandadeulElevation.flat,
                                    modifier = Modifier.size(HandadeulSizes.calendarDayCellSize),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                fontFeatureSettings = "tnum",
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat((7 - week.size).coerceAtLeast(0)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(HandadeulSizes.calendarDayCellSize),
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = HandadeulBorders.defaultWidth,
                color = extendedColors.divider,
            )

            // 고정 높이 하단 액션 바: 좌측 '오늘로 이동' / 우측 '접기'
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = HandadeulSpacing.xxs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = {
                            monthAnchor = LocalDate(todayDate.year, todayDate.month.ordinal + 1, 1)
                        },
                        enabled = !isTodayMonth,
                        shape = HandadeulRadii.Chip,
                        color = if (!isTodayMonth) extendedColors.surfaceSubtle else colorScheme.surface,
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
                            Text(
                                text = "오늘로 이동",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!isTodayMonth) colorScheme.primary else extendedColors.textInactive,
                            )
                        }
                    }

                    Surface(
                        onClick = onDismiss,
                        shape = HandadeulRadii.Chip,
                        color = extendedColors.surfaceSubtle,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
                    ) {
                        Box(
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.md,
                                vertical = HandadeulSpacing.xxs,
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "접기",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardModeSegmentToggle(
    useDurationMode: Boolean,
    onSelectMode: (Boolean) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = extendedColors.surfaceSubtle,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.xs),
        ) {
            val segmentWidth = maxWidth / 2f
            val thumbOffset by animateDpAsState(
                targetValue = if (useDurationMode) HandadeulElevation.flat else segmentWidth,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "wizardModeThumbOffset",
            )

            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(segmentWidth)
                    .height(HandadeulSizes.utilityBarPillHeight)
                    .clip(RoundedCornerShape(HandadeulRadii.sm))
                    .background(colorScheme.primary),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HandadeulSizes.utilityBarPillHeight),
            ) {
                listOf(true to "기간으로 설정", false to "하루 장 수로 설정").forEach { (isDur, label) ->
                    val selected = useDurationMode == isDur
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 180),
                        label = "wizardModeLabelColor",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(HandadeulRadii.sm))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelectMode(isDur) },
                            )
                            .padding(horizontal = HandadeulSpacing.sm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardNumberStepper(
    label: String,
    currentValue: Int,
    unitSuffix: String,
    maxValue: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onApplyDirectValue: (Int) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var isEditing by remember { mutableStateOf(false) }
    var rawInput by remember(currentValue) { mutableStateOf(currentValue.toString()) }
    val focusRequester = remember { FocusRequester() }

    val parsed = rawInput.trim().toIntOrNull()
    val isValid = parsed != null && parsed in 1..maxValue

    fun applyDirect() {
        if (isValid && parsed != null) {
            onApplyDirectValue(parsed)
            isEditing = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = colorScheme.surface,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HandadeulSpacing.md, vertical = HandadeulSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    IconButton(
                        onClick = onDecrease,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_remove),
                            contentDescription = "줄이기",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurface,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(HandadeulRadii.Chip)
                            .clickable {
                                rawInput = currentValue.toString()
                                isEditing = !isEditing
                            }
                            .padding(
                                horizontal = HandadeulSpacing.sm,
                                vertical = HandadeulSpacing.xs,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "$currentValue$unitSuffix",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onIncrease,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_add),
                            contentDescription = "늘리기",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurface,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isEditing,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = HandadeulSpacing.md,
                            end = HandadeulSpacing.md,
                            bottom = HandadeulSpacing.sm,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = HandadeulSizes.timestampComposerMinHeight),
                        shape = RoundedCornerShape(HandadeulRadii.md),
                        color = extendedColors.surfaceSubtle,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HandadeulSpacing.sm, vertical = HandadeulSpacing.xs),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (rawInput.isEmpty()) {
                                Text(
                                    text = "1~$maxValue$unitSuffix 직접 입력",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extendedColors.textMuted,
                                )
                            }
                            BasicTextField(
                                value = rawInput,
                                onValueChange = { input -> rawInput = input.filter { it.isDigit() } },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = colorScheme.onSurface,
                                    fontFeatureSettings = "tnum",
                                ),
                                cursorBrush = SolidColor(colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { applyDirect() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }
                    }
                    Surface(
                        onClick = ::applyDirect,
                        enabled = isValid,
                        shape = HandadeulRadii.Pill,
                        color = if (isValid) colorScheme.primary else extendedColors.disabledPrimaryContainer,
                        contentColor = if (isValid) colorScheme.onPrimary else extendedColors.disabledPrimaryContent,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Text(
                            text = "적용",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.md,
                                vertical = HandadeulSpacing.sm,
                            ),
                        )
                    }
                }
            }
        }
    }
}

private fun nextMondayAfter(date: LocalDate): LocalDate {
    val daysUntilMonday = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> 7
        DayOfWeek.TUESDAY -> 6
        DayOfWeek.WEDNESDAY -> 5
        DayOfWeek.THURSDAY -> 4
        DayOfWeek.FRIDAY -> 3
        DayOfWeek.SATURDAY -> 2
        DayOfWeek.SUNDAY -> 1
    }
    return date.plus(DatePeriod(days = daysUntilMonday))
}

private fun isValidTimeHHmm(raw: String): Boolean {
    val parts = raw.trim().split(":")
    if (parts.size != 2) return false
    val hour = parts[0].toIntOrNull() ?: return false
    val minute = parts[1].toIntOrNull() ?: return false
    return hour in 0..23 && minute in 0..59
}

private fun previewBooks(): List<BibleBookInfo> =
    CanonicalBibleCatalog.books.map { b ->
        BibleBookInfo(b.id, b.testament, b.chapters, "ko", b.koFull, b.koShort, b.koSort)
    }

@Preview
@Composable
private fun ReadingPlanWizardLightPreview() {
    HandadeulTheme(darkTheme = false) {
        ReadingPlanWizardScreen(
            availableBooks = previewBooks(),
            onNavigateBack = {},
            onCreatePlan = { _, _, _, _, _, _, _ -> },
        )
    }
}

@Preview
@Composable
private fun ReadingPlanWizardDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        ReadingPlanWizardScreen(
            availableBooks = previewBooks(),
            onNavigateBack = {},
            onCreatePlan = { _, _, _, _, _, _, _ -> },
        )
    }
}
