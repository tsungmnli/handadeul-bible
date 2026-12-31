package com.tsungmn.handadeulbible.ui.screens.appendix

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.AppendixEntry
import com.tsungmn.handadeulbible.domain.model.LanguageInfo
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonCard
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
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
import handadeul_bible.shared.generated.resources.ic_book_2
import handadeul_bible.shared.generated.resources.ic_content_copy
import handadeul_bible.shared.generated.resources.ic_text_decrease
import handadeul_bible.shared.generated.resources.ic_text_increase
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

/**
 * 다국어 부록 화면 (Phase 3.3)
 * - 사도신경 · 주기도문 · 십계명 · 교독문 (ko / en / ja / zh-Hans / zh-Hant / mn)
 * - Noto Serif 본문 리더 + 글자 크기 조절 + 원탭 복사
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppendixScreen(
    uiState: AppendixUiState,
    baseScriptureScale: Float = 1.0f,
    onSelectLanguage: (String) -> Unit,
    onSelectEntry: (String) -> Unit,
    onDecreaseFontScale: () -> Unit,
    onIncreaseFontScale: () -> Unit,
    onRetry: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val clipboardManager = LocalClipboardManager.current
    var toastMessage by remember { mutableStateOf<String?>(null) }

    PlatformBackHandler(enabled = true, onBack = onNavigateBack)

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2000L)
            toastMessage = null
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
                title = "부록",
                tintedBackground = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(
                        onClick = onDecreaseFontScale,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_text_decrease),
                            contentDescription = "글자 작게",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurface,
                        )
                    }
                    IconButton(
                        onClick = onIncreaseFontScale,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_text_increase),
                            contentDescription = "글자 크게",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onSurface,
                        )
                    }
                },
            )

            when (uiState) {
                is AppendixUiState.Loading -> {
                    AdaptiveContentContainer(
                        maxWidth = HandadeulSizes.readableMaxWidth,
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
                            HandadeulSkeletonCard()
                            HandadeulSkeletonCard()
                        }
                    }
                }

                is AppendixUiState.Error -> {
                    AdaptiveContentContainer(
                        maxWidth = HandadeulSizes.readableMaxWidth,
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
                                title = "부록을 불러오지 못했어요",
                                description = uiState.message,
                                onRetry = onRetry,
                            )
                        }
                    }
                }

                is AppendixUiState.Success -> {
                    val content = uiState.content
                    val selectedEntry = content.entries.firstOrNull { it.slug == content.selectedSlug }
                        ?: content.entries.firstOrNull()

                    if (selectedEntry == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalSafeDrawingPadding()
                                .padding(HandadeulSpacing.screenHorizontal),
                        ) {
                            HandadeulEmptyState(
                                iconRes = Res.drawable.ic_book_2,
                                title = "표시할 예전이 없습니다",
                                description = "다른 언어를 선택해 보세요.",
                            )
                        }
                    } else {
                        val scriptType = when (selectedEntry.languageCode) {
                            "ko" -> HandadeulScriptType.HANGUL
                            "ja", "zh-Hans", "zh-Hant" -> HandadeulScriptType.CJK
                            else -> HandadeulScriptType.LATIN_CYRILLIC
                        }
                        val scriptureFontFamily = rememberHandadeulScriptureFontFamily(scriptType)
                        val effectiveScale = (baseScriptureScale * content.localFontScale).coerceIn(0.8f, 1.8f)

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalSafeDrawingPadding(),
                        ) {
                            val isWideLayout = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint

                            if (isWideLayout) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    // 좌측 마스터 패널: 언어 선택(경량 칩) + 예전 목록(카드)
                                    Column(
                                        modifier = Modifier
                                            .weight(0.34f)
                                            .fillMaxHeight()
                                            .verticalScroll(rememberScrollState())
                                            .padding(
                                                horizontal = HandadeulSpacing.md,
                                                vertical = HandadeulSpacing.md,
                                            ),
                                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                            Text(
                                                text = "언어",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extendedColors.textMuted,
                                            )
                                            CompositionLocalProvider(
                                                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                            ) {
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                                ) {
                                                    content.languages.forEach { lang ->
                                                        AppendixLanguageChip(
                                                            text = lang.nativeName,
                                                            selected = lang.code == content.selectedLanguageCode,
                                                            onClick = { onSelectLanguage(lang.code) },
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(
                                            thickness = HandadeulBorders.defaultWidth,
                                            color = extendedColors.divider,
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                            Text(
                                                text = "예전",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extendedColors.textMuted,
                                            )
                                            content.entries.forEach { entry ->
                                                AppendixEntryCard(
                                                    title = entry.title,
                                                    selected = entry.slug == selectedEntry.slug,
                                                    onClick = { onSelectEntry(entry.slug) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                    }

                                    VerticalDivider(
                                        thickness = HandadeulBorders.defaultWidth,
                                        color = extendedColors.divider,
                                    )

                                    // 우측 상세 리더 패널: Noto Serif 본문 (최대 720dp)
                                    Column(
                                        modifier = Modifier
                                            .weight(0.66f)
                                            .fillMaxHeight()
                                            .verticalScroll(rememberScrollState())
                                            .padding(
                                                horizontal = HandadeulSpacing.screenHorizontal,
                                                vertical = HandadeulSpacing.md,
                                            ),
                                    ) {
                                        AdaptiveContentContainer(maxWidth = HandadeulSizes.readableMaxWidth) {
                                            AppendixReaderCard(
                                                entry = selectedEntry,
                                                scriptureFontFamily = scriptureFontFamily,
                                                effectiveScale = effectiveScale,
                                                onCopy = {
                                                    clipboardManager.setText(
                                                        AnnotatedString("${selectedEntry.title}\n\n${selectedEntry.body}"),
                                                    )
                                                    toastMessage = "복사했어요."
                                                },
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = HandadeulSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                                ) {
                                    // 1. 언어 선택 (경량 컴팩트 필)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "언어",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extendedColors.textMuted,
                                            modifier = Modifier.padding(start = HandadeulSpacing.screenHorizontal),
                                        )
                                        CompositionLocalProvider(
                                            LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                        ) {
                                            LazyRow(
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(
                                                    start = HandadeulSpacing.sm,
                                                    end = HandadeulSpacing.screenHorizontal,
                                                ),
                                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                items(
                                                    items = content.languages,
                                                    key = { it.code },
                                                    contentType = { "appendix_language" },
                                                ) { lang ->
                                                    AppendixLanguageChip(
                                                        text = lang.nativeName,
                                                        selected = lang.code == content.selectedLanguageCode,
                                                        onClick = { onSelectLanguage(lang.code) },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 2. 예전 선택 (시각 위계가 분리된 카드형 탭)
                                    CompositionLocalProvider(
                                        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                    ) {
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(horizontal = HandadeulSpacing.screenHorizontal),
                                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            items(
                                                items = content.entries,
                                                key = { "${it.languageCode}_${it.slug}" },
                                                contentType = { "appendix_entry" },
                                            ) { entry ->
                                                AppendixEntryCard(
                                                    title = entry.title,
                                                    selected = entry.slug == selectedEntry.slug,
                                                    onClick = { onSelectEntry(entry.slug) },
                                                )
                                            }
                                        }
                                    }

                                    // 3. Noto Serif 본문 카드
                                    AppendixReaderCard(
                                        entry = selectedEntry,
                                        scriptureFontFamily = scriptureFontFamily,
                                        effectiveScale = effectiveScale,
                                        onCopy = {
                                            clipboardManager.setText(
                                                AnnotatedString("${selectedEntry.title}\n\n${selectedEntry.body}"),
                                            )
                                            toastMessage = "복사했어요."
                                        },
                                        modifier = Modifier.padding(horizontal = HandadeulSpacing.screenHorizontal),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HandadeulToastHost(
            toast = toastMessage?.let { HandadeulToastData(message = it, iconRes = Res.drawable.ic_content_copy) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(HandadeulSpacing.md),
        )
    }
}

@Composable
private fun AppendixLanguageChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primaryContainer else extendedColors.surfaceSubtle,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "appendixLangContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimaryContainer else extendedColors.textMuted,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "appendixLangContent",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = HandadeulRadii.Chip,
        color = containerColor,
        contentColor = contentColor,
        border = if (selected) null else {
            BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
        },
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = modifier
            .handadeulPressScale(interactionSource = interactionSource)
            .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight)
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
            },
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = HandadeulSpacing.sm,
                vertical = HandadeulSpacing.xs,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AppendixEntryCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = if (selected) extendedColors.selectedSurface else colorScheme.surface,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "appendixEntryContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else colorScheme.onSurface,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "appendixEntryContent",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = if (selected) HandadeulBorders.selectedWidth else HandadeulBorders.defaultWidth,
            color = if (selected) colorScheme.primary else colorScheme.outlineVariant,
        ),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = modifier
            .handadeulPressScale(
                interactionSource = interactionSource,
                targetScale = HandadeulMotion.PressScaleSubtle,
            )
            .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
            .semantics {
                this.selected = selected
                this.role = Role.Tab
            },
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = HandadeulSpacing.md,
                vertical = HandadeulSpacing.sm,
            ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AppendixReaderCard(
    entry: AppendixEntry,
    scriptureFontFamily: FontFamily,
    effectiveScale: Float,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = colorScheme.surface,
        border = BorderStroke(
            HandadeulBorders.defaultWidth,
            colorScheme.outlineVariant,
        ),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Column(
            modifier = Modifier.padding(HandadeulSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = entry.title,
                    style = HandadeulTheme.scriptureTypography.scriptureTitle.copy(
                        fontFamily = scriptureFontFamily,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                ) {
                    val copyInteractionSource = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onCopy,
                        interactionSource = copyInteractionSource,
                        shape = HandadeulRadii.Chip,
                        color = extendedColors.surfaceSubtle,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                        modifier = Modifier
                            .padding(start = HandadeulSpacing.sm)
                            .handadeulPressScale(interactionSource = copyInteractionSource)
                            .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight),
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
                                painter = painterResource(Res.drawable.ic_content_copy),
                                contentDescription = "복사",
                                modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                tint = colorScheme.primary,
                            )
                            Text(
                                text = "복사",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.primary,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = HandadeulBorders.defaultWidth,
                color = extendedColors.divider,
            )

            val bodyStyle = HandadeulTheme.scriptureTypography.scriptureBody.copy(
                fontFamily = scriptureFontFamily,
                fontSize = HandadeulTheme.scriptureTypography.scriptureBody.fontSize * effectiveScale,
                lineHeight = HandadeulTheme.scriptureTypography.scriptureBody.lineHeight * effectiveScale,
            )

            when (entry.category) {
                "RESPONSIVE" -> {
                    val lines = entry.body.split('\n').filter { it.isNotBlank() }
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        lines.forEach { rawLine ->
                            val sepIdx = rawLine.indexOfFirst { it == ':' || it == '：' }
                            val speaker = if (sepIdx > 0) rawLine.substring(0, sepIdx).trim() else null
                            val textPart = if (sepIdx > 0) rawLine.substring(sepIdx + 1).trim() else rawLine
                            val isCongregation = speaker != null && (
                                speaker.contains("회중") ||
                                    speaker.contains("Чуулган") ||
                                    speaker.contains("Congregation") ||
                                    speaker.contains("会衆") ||
                                    speaker == "应" ||
                                    speaker == "應"
                                )
                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs)) {
                                if (speaker != null) {
                                    Text(
                                        text = speaker,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCongregation) colorScheme.primary else extendedColors.textMuted,
                                    )
                                }
                                Text(
                                    text = textPart,
                                    style = bodyStyle,
                                    color = if (isCongregation) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                "LAW" -> {
                    val lines = entry.body.split('\n').filter { it.isNotBlank() }
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        lines.forEach { line ->
                            Text(
                                text = line,
                                style = bodyStyle,
                                color = colorScheme.onSurface,
                            )
                        }
                    }
                }

                else -> {
                    Text(
                        text = entry.body,
                        style = bodyStyle,
                        color = colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun AppendixLightPreview() {
    HandadeulTheme(darkTheme = false) {
        AppendixScreen(
            uiState = AppendixUiState.Success(sampleAppendixContent("ko")),
            onSelectLanguage = {},
            onSelectEntry = {},
            onDecreaseFontScale = {},
            onIncreaseFontScale = {},
            onRetry = {},
            onNavigateBack = {},
        )
    }
}

@Preview
@Composable
private fun AppendixDarkMongolianPreview() {
    HandadeulTheme(darkTheme = true) {
        AppendixScreen(
            uiState = AppendixUiState.Success(sampleAppendixContent("mn")),
            onSelectLanguage = {},
            onSelectEntry = {},
            onDecreaseFontScale = {},
            onIncreaseFontScale = {},
            onRetry = {},
            onNavigateBack = {},
        )
    }
}

private fun sampleAppendixContent(lang: String) = AppendixContent(
    languages = listOf(
        LanguageInfo("ko", "한국어", "HANGUL", "CHOSEONG", false, "noto_serif_kr"),
        LanguageInfo("en", "English", "LATIN", "ALPHABET", false, "noto_serif"),
        LanguageInfo("ja", "日本語", "CJK", "KANA", false, "noto_serif_jp"),
        LanguageInfo("zh-Hant", "繁體中文", "HAN", "PINYIN", false, "noto_serif_tc"),
        LanguageInfo("zh-Hans", "简体中文", "HAN", "PINYIN", false, "noto_serif_sc"),
        LanguageInfo("mn", "Монгол хэл", "CYRILLIC", "ALPHABET", false, "noto_serif"),
    ),
    selectedLanguageCode = lang,
    entries = if (lang == "mn") {
        listOf(
            AppendixEntry(
                slug = "responsive_reading",
                languageCode = "mn",
                category = "RESPONSIVE",
                title = "Хариулан унших үг",
                body = "Удирдагч: ЭЗЭН бол миний хоньчин. Надад дутагдах зүйл үгүй.\nЧуулган: Тэр намайг ногоон бэлчээрт хэвтүүлж, нам гүм усны дэргэд хөтөлдөг.",
                sortOrder = 4,
            ),
        )
    } else {
        listOf(
            AppendixEntry(
                slug = "apostles_creed",
                languageCode = "ko",
                category = "CREED",
                title = "사도신경",
                body = "전능하사 천지를 만드신 하나님 아버지를 내가 믿사오며 그 외아들 우리 주 예수 그리스도를 믿사오니...",
                sortOrder = 1,
            ),
            AppendixEntry(
                slug = "responsive_reading",
                languageCode = "ko",
                category = "RESPONSIVE",
                title = "교독문",
                body = "인도자: 여호와는 나의 목자시니 내게 부족함이 없으리로다\n회중: 그가 나를 푸른 풀밭에 누이시며 쉴 만한 물 가로 인도하시는도다",
                sortOrder = 4,
            ),
        )
    },
    selectedSlug = if (lang == "mn") "responsive_reading" else "apostles_creed",
)
