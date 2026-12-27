package com.tsungmn.handadeulbible.ui.screens.bible

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.domain.model.BibleBookInfo
import com.tsungmn.handadeulbible.domain.model.TranslationInfo
import com.tsungmn.handadeulbible.domain.model.VisualMediaAttachment
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOptionButton
import com.tsungmn.handadeulbible.ui.components.BibleTranslationOrder
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.FloatingDockAction
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSheetActionRow
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonCard
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.TwoTierFloatingActionDock
import com.tsungmn.handadeulbible.ui.components.VerseBlock
import com.tsungmn.handadeulbible.ui.components.VerseSelectionMode
import com.tsungmn.handadeulbible.ui.components.WorshipModeToggle
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulScriptType
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_book_2
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_content_copy
import handadeul_bible.shared.generated.resources.ic_edit
import handadeul_bible.shared.generated.resources.ic_keyboard_arrow_down
import handadeul_bible.shared.generated.resources.ic_language
import handadeul_bible.shared.generated.resources.ic_text_decrease
import handadeul_bible.shared.generated.resources.ic_text_increase
import handadeul_bible.shared.generated.resources.ic_visibility
import org.jetbrains.compose.resources.painterResource

/**
 * 한다들성경 다국어 병렬 성경 리더 화면 (Phase 2.3 + Phase 2.4)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleScreen(
    uiState: BibleUiState,
    isWorshipMode: Boolean,
    worshipScriptureScale: Float,
    onToggleWorshipMode: () -> Unit,
    onOpenPassage: (bookId: Int, chapter: Int, targetVerse: Int?) -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onToggleVerseSelection: (Int) -> Unit,
    onClearSelection: () -> Unit,
    onToggleBookmarkSelected: () -> Unit,
    onToggleHighlightSelected: () -> Unit,
    onSaveMemoForSelected: (String) -> Unit,
    onBuildCopyTextForSelected: () -> String?,
    onIncreaseFontScale: () -> Unit,
    onDecreaseFontScale: () -> Unit,
    onTranslationClicked: (String) -> Unit,
    onQuickJumpQueryChanged: (String) -> Unit,
    onRequestVerseNumbers: (BibleBookInfo, Int) -> Unit,
    onOpenSheet: (BibleActiveSheet, VisualMediaAttachment?) -> Unit,
    onDismissSheet: () -> Unit,
    onSwitchIntroLanguage: (String) -> Unit,
    onClearSnackbar: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 상단 헤더: 책·장 퀵점프 버튼 + 언어 선택 + 예배 모드
            BibleReaderTopBar(
                title = when (uiState) {
                    is BibleUiState.Success -> "${uiState.content.currentBook.fullName} ${uiState.content.chapter}장"
                    else -> "성경"
                },
                isWorshipMode = isWorshipMode,
                onTitleClick = {
                    if (uiState is BibleUiState.Success) {
                        onOpenSheet(BibleActiveSheet.QuickJump, null)
                    }
                },
                onOpenTranslations = {
                    if (uiState is BibleUiState.Success) {
                        onOpenSheet(BibleActiveSheet.TranslationPicker, null)
                    }
                },
                onToggleWorshipMode = onToggleWorshipMode,
            )

            when (uiState) {
                is BibleUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(HandadeulSpacing.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        repeat(4) { HandadeulSkeletonCard() }
                    }
                }
                is BibleUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HandadeulSpacing.screenHorizontal),
                    ) {
                        HandadeulErrorState(
                            title = "성경을 불러오지 못했어요",
                            description = uiState.message,
                            onRetry = onRetry,
                        )
                    }
                }
                is BibleUiState.Success -> {
                    val content = uiState.content
                    val listState = rememberLazyListState()
                    LaunchedEffect(content.currentBook.bookId, content.chapter, content.highlightedVerseNumber) {
                        val target = content.highlightedVerseNumber ?: return@LaunchedEffect
                        val idx = content.verses.indexOfFirst { it.verseNumber == target }
                        if (idx >= 0) listState.animateScrollToItem(idx)
                    }

                    // 서브 툴바: 역본 요약 + 글자 크기 +- + 이해하기
                    BibleSubToolbar(
                        primaryName = content.primaryTranslation.name,
                        secondaryName = content.secondaryTranslation?.name,
                        hasIntro = content.bookIntroduction != null,
                        relatedSermonCount = content.relatedSermonCount,
                        onOpenTranslations = { onOpenSheet(BibleActiveSheet.TranslationPicker, null) },
                        onDecreaseFont = onDecreaseFontScale,
                        onIncreaseFont = onIncreaseFontScale,
                        onOpenIntro = { onOpenSheet(BibleActiveSheet.BookIntro, null) },
                    )
                    HorizontalDivider(
                        thickness = HandadeulBorders.defaultWidth,
                        color = HandadeulTheme.colors.divider,
                    )

                    if (content.verses.isEmpty()) {
                        HandadeulEmptyState(
                            iconRes = Res.drawable.ic_book_2,
                            title = "아직 등록되지 않은 장이에요",
                            description = "샘플 데이터는 창세기 1장, 출애굽기 25장, 잠언 16장, 전도서 1장에서 확인할 수 있어요.",
                            actionText = "창세기 1장으로 이동",
                            onActionClick = { onOpenPassage(1, 1, null) },
                        )
                    } else {
                        val selectionActive = content.selectedVerses.isNotEmpty()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = HandadeulSpacing.sm,
                                end = HandadeulSpacing.sm,
                                top = HandadeulSpacing.sm,
                                bottom = HandadeulSizes.bottomBarHeight + HandadeulSpacing.xl,
                            ),
                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        ) {
                            items(content.verses, key = { it.verseNumber }) { verse ->
                                val mode = when {
                                    !selectionActive -> VerseSelectionMode.None
                                    verse.verseNumber in content.selectedVerses -> VerseSelectionMode.Selected
                                    else -> VerseSelectionMode.Unselected
                                }
                                VerseBlock(
                                    verseNumber = verse.verseNumber,
                                    primaryText = verse.primaryText,
                                    secondaryText = verse.secondaryText,
                                    primaryScriptType = verse.primaryScriptType,
                                    secondaryScriptType = verse.secondaryScriptType,
                                    selectionMode = mode,
                                    isBookmarked = verse.isBookmarked,
                                    isHighlighted = verse.isHighlighted || verse.verseNumber == content.highlightedVerseNumber,
                                    memoCount = verse.memoCount,
                                    hasVisualMedia = verse.hasVisualMedia,
                                    relatedSermonCount = verse.relatedSermonCount,
                                    fontScaleMultiplier = content.userFontScale * worshipScriptureScale,
                                    onClick = { onToggleVerseSelection(verse.verseNumber) },
                                    onLongClick = { onToggleVerseSelection(verse.verseNumber) },
                                    onVisualMediaClick = {
                                        val attachment = content.chapterMediaAttachments.firstOrNull {
                                            verse.verseNumber in it.verseStart..it.verseEnd
                                        }
                                        onOpenSheet(BibleActiveSheet.VisualMedia, attachment)
                                    },
                                    onMemoClick = { onOpenSheet(BibleActiveSheet.MemoEditor, null) },
                                )
                            }

                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = HandadeulSpacing.sm,
                                            vertical = HandadeulSpacing.lg,
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                ) {
                                    HandadeulButton(
                                        text = "이전 장",
                                        onClick = onPreviousChapter,
                                        variant = HandadeulButtonVariant.Default,
                                        compactShape = true,
                                        enabled = content.chapter > 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    HandadeulButton(
                                        text = "다음 장",
                                        onClick = onNextChapter,
                                        variant = HandadeulButtonVariant.Default,
                                        compactShape = true,
                                        enabled = content.chapter < content.currentBook.chapterCount,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    // 스낵바 안내 (복사·북마크 등)
                    AnimatedVisibility(
                        visible = content.snackbarMessage != null,
                        enter = fadeIn() + slideInVertically { it },
                        exit = fadeOut() + slideOutVertically { it },
                    ) {
                        val msg = content.snackbarMessage.orEmpty()
                        LaunchedEffect(msg) {
                            kotlinx.coroutines.delay(2000L)
                            onClearSnackbar()
                        }
                    }

                    // 모달 시트 모음
                    when (content.activeSheet) {
                        BibleActiveSheet.QuickJump -> {
                            BibleQuickJumpSheet(
                                currentBook = content.currentBook,
                                currentChapter = content.chapter,
                                books = content.availableBooks,
                                query = content.quickJumpQuery,
                                quickJumpMatch = content.quickJumpMatch,
                                searchResults = content.searchResults,
                                verseNumbersPreview = content.quickJumpVersesPreview,
                                onQueryChange = onQuickJumpQueryChanged,
                                onRequestVerseNumbers = onRequestVerseNumbers,
                                onSelectPassage = { bookId, ch, v ->
                                    onDismissSheet()
                                    onOpenPassage(bookId, ch, v)
                                },
                                onDismiss = onDismissSheet,
                            )
                        }

                        BibleActiveSheet.TranslationPicker -> {
                            TranslationPickerSheet(
                                translations = content.availableTranslations,
                                primaryId = content.primaryTranslation.id,
                                secondaryId = content.secondaryTranslation?.id,
                                onClickTranslation = onTranslationClicked,
                                onDismiss = onDismissSheet,
                            )
                        }

                        BibleActiveSheet.BookIntro -> {
                            content.bookIntroduction?.let { intro ->
                                HandadeulBottomSheet(
                                    onDismissRequest = onDismissSheet,
                                    isFormSheet = true,
                                    title = intro.title,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                        ClipChip(
                                            text = "한국어",
                                            selected = content.introLanguageCode == "ko",
                                            onClick = { onSwitchIntroLanguage("ko") },
                                        )
                                        ClipChip(
                                            text = "Монгол хэл",
                                            selected = content.introLanguageCode == "mn",
                                            onClick = { onSwitchIntroLanguage("mn") },
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                                    ) {
                                        intro.sections.forEach { section ->
                                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                                Text(
                                                    text = section.heading,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                section.paragraphs.forEach { p ->
                                                    Text(
                                                        text = p,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        BibleActiveSheet.VisualMedia -> {
                            val attachment = content.selectedMediaAttachment
                            HandadeulBottomSheet(
                                onDismissRequest = onDismissSheet,
                                isFormSheet = true,
                                iconRes = Res.drawable.ic_visibility,
                                iconTint = MaterialTheme.colorScheme.primary,
                                title = "3D 성경 시각화 (Phase 7 예정)",
                            ) {
                                Text(
                                    text = "이 구절은 성막·성전 규빗 크기와 재료를 3D/도면으로 확인할 수 있도록 메타데이터가 연결되어 있습니다.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (attachment?.dimensionsMetaJson != null) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(HandadeulRadii.md),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = if (isDark) {
                                            BorderStroke(HandadeulBorders.defaultWidth, HandadeulTheme.colors.divider)
                                        } else null,
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                    ) {
                                        Text(
                                            text = "출애굽기 ${attachment.chapter}:${attachment.verseStart}~${attachment.verseEnd} · 길이 2.5규빗(약 114cm) × 너비 1.5규빗(약 69cm) × 높이 1.5규빗(약 69cm)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(HandadeulSpacing.md),
                                        )
                                    }
                                }
                                HandadeulButton(
                                    text = "닫기",
                                    onClick = onDismissSheet,
                                    variant = HandadeulButtonVariant.Confirm,
                                    compactShape = true,
                                )
                            }
                        }

                        BibleActiveSheet.MemoEditor -> {
                            var memoText by remember { mutableStateOf("") }
                            HandadeulBottomSheet(
                                onDismissRequest = onDismissSheet,
                                isFormSheet = true,
                                title = "구절 메모 작성",
                            ) {
                                HandadeulTextField(
                                    value = memoText,
                                    onValueChange = { memoText = it },
                                    placeholder = "묵상 내용을 남겨보세요",
                                    singleLine = false,
                                )
                                HandadeulSheetActionRow(
                                    cancelText = "취소",
                                    confirmText = "저장",
                                    confirmEnabled = memoText.isNotBlank(),
                                    onCancel = onDismissSheet,
                                    onConfirm = {
                                        onSaveMemoForSelected(memoText)
                                        onDismissSheet()
                                    },
                                )
                            }
                        }

                        BibleActiveSheet.None -> Unit
                    }
                }
            }
        }

        // 선택된 구절이 있을 때 나타나는 2단 플로팅 액션 도크 (유일하게 그림자 4dp 허용)
        val successContent = (uiState as? BibleUiState.Success)?.content
        AnimatedVisibility(
            visible = successContent != null && successContent.selectedVerses.isNotEmpty(),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(HandadeulSpacing.lg),
        ) {
            TwoTierFloatingActionDock(
                actions = listOf(
                    FloatingDockAction(
                        iconRes = Res.drawable.ic_content_copy,
                        contentDescription = "복사",
                        isEmphasized = true,
                        onClick = {
                            onBuildCopyTextForSelected()?.let { copied ->
                                clipboardManager.setText(AnnotatedString(copied))
                            }
                        },
                    ),
                    FloatingDockAction(
                        iconRes = Res.drawable.ic_bookmark,
                        contentDescription = "북마크",
                        onClick = onToggleBookmarkSelected,
                    ),
                    FloatingDockAction(
                        iconRes = Res.drawable.ic_edit,
                        contentDescription = "메모",
                        onClick = { onOpenSheet(BibleActiveSheet.MemoEditor, null) },
                    ),
                    FloatingDockAction(
                        iconRes = Res.drawable.ic_close,
                        contentDescription = "선택 해제",
                        onClick = onClearSelection,
                    ),
                ),
            )
        }

        // 가벼운 플로팅 토스트 메시지
        val snackMessage = successContent?.snackbarMessage
        if (snackMessage != null) {
            Surface(
                shape = HandadeulRadii.Chip,
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = HandadeulSizes.bottomBarHeight + HandadeulSpacing.md),
            ) {
                Text(
                    text = snackMessage,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(
                        horizontal = HandadeulSpacing.lg,
                        vertical = HandadeulSpacing.sm,
                    ),
                )
            }
        }
    }
}

@Composable
private fun BibleReaderTopBar(
    title: String,
    isWorshipMode: Boolean,
    onTitleClick: () -> Unit,
    onOpenTranslations: () -> Unit,
    onToggleWorshipMode: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(HandadeulTheme.colors.backgroundTinted)
            .statusBarsPadding()
            .padding(
                start = HandadeulSpacing.md,
                end = HandadeulSpacing.sm,
                top = HandadeulSpacing.sm,
                bottom = HandadeulSpacing.sm,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        Surface(
            onClick = onTitleClick,
            shape = HandadeulRadii.Chip,
            color = HandadeulTheme.colors.backgroundTinted,
            contentColor = MaterialTheme.colorScheme.onBackground,
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = Modifier.weight(1f, fill = false),
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = HandadeulSpacing.sm,
                    vertical = HandadeulSpacing.xs,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    painter = painterResource(Res.drawable.ic_keyboard_arrow_down),
                    contentDescription = "성경 장 선택",
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        IconButton(
            onClick = onOpenTranslations,
            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_language),
                contentDescription = "역본 및 병렬 언어 선택",
                modifier = Modifier.size(HandadeulSizes.iconDefault),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        WorshipModeToggle(
            isWorshipMode = isWorshipMode,
            onToggle = onToggleWorshipMode,
        )
    }
}

@Composable
private fun BibleSubToolbar(
    primaryName: String,
    secondaryName: String?,
    hasIntro: Boolean,
    relatedSermonCount: Int,
    onOpenTranslations: () -> Unit,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onOpenIntro: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = HandadeulSpacing.md,
                end = HandadeulSpacing.xs,
                top = HandadeulSpacing.xxs,
                bottom = HandadeulSpacing.xxs,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        Surface(
            onClick = onOpenTranslations,
            shape = HandadeulRadii.Chip,
            color = MaterialTheme.colorScheme.background,
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = if (secondaryName != null) "$primaryName · $secondaryName" else primaryName,
                style = MaterialTheme.typography.bodyMedium,
                color = HandadeulTheme.colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(
                    horizontal = HandadeulSpacing.xs,
                    vertical = HandadeulSpacing.xxs,
                ),
            )
        }
        if (hasIntro) {
            ClipChip(text = "이해하기", selected = false, onClick = onOpenIntro)
        }
        if (relatedSermonCount > 0) {
            ClipChip(text = "설교 $relatedSermonCount", selected = true, onClick = {})
        }
        IconButton(
            onClick = onDecreaseFont,
            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_text_decrease),
                contentDescription = "글자 작게",
                modifier = Modifier.size(HandadeulSizes.iconInline),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(
            onClick = onIncreaseFont,
            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_text_increase),
                contentDescription = "글자 크게",
                modifier = Modifier.size(HandadeulSizes.iconInline),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TranslationPickerSheet(
    translations: List<TranslationInfo>,
    primaryId: String,
    secondaryId: String?,
    onClickTranslation: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    HandadeulBottomSheet(
        onDismissRequest = onDismiss,
        isFormSheet = true,
        title = "성경 역본 / 병렬 언어 선택",
    ) {
        Text(
            text = "1차 역본은 기본으로 표시되고, 다른 역본을 탭하면 2차 병렬 역본으로 함께 읽을 수 있어요.",
            style = MaterialTheme.typography.bodyMedium,
            color = HandadeulTheme.colors.textMuted,
        )
        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
            translations.forEach { tr ->
                val order = when (tr.id) {
                    primaryId -> BibleTranslationOrder.Primary
                    secondaryId -> BibleTranslationOrder.Secondary
                    else -> BibleTranslationOrder.None
                }
                BibleTranslationOptionButton(
                    name = tr.name,
                    languageLabel = tr.languageCode.uppercase(),
                    order = order,
                    onClick = { onClickTranslation(tr.id) },
                )
            }
        }
        HandadeulButton(
            text = "확인",
            onClick = onDismiss,
            variant = HandadeulButtonVariant.Confirm,
            compactShape = true,
        )
    }
}

private fun previewBibleContent(bookId: Int = 1, chapter: Int = 1): BibleContentState {
    val gen = BibleBookInfo(1, "OT", 50, "ko", "창세기", "창", "ㅊ")
    val exod = BibleBookInfo(2, "OT", 40, "ko", "출애굽기", "출", "ㅊ")
    val ko = TranslationInfo("ko_krv", "ko", "개역개정", "개역", true, 1)
    val mn = TranslationInfo("mn_mbs", "mn", "Ариун Библи", "MBS", true, 1)
    return BibleContentState(
        currentBook = if (bookId == 2) exod else gen,
        chapter = chapter,
        primaryTranslation = ko,
        secondaryTranslation = mn,
        availableTranslations = listOf(ko, mn),
        availableBooks = listOf(gen, exod),
        availableChapters = listOf(1, 25),
        allLanguageBooks = listOf(gen, exod),
        verses = if (bookId == 2) {
            listOf(
                BibleVerseUiModel(
                    verseNumber = 10,
                    primaryText = "그들은 조각목으로 궤를 짜되 길이는 두 규빗 반, 너비는 한 규빗 반, 높이는 한 규빗 반이 되게 하고",
                    secondaryText = "Тэд хуайс модоор хоёр тохой хагас урт, нэг тохой хагас өргөн, нэг тохой хагас өндөртэй авдар хийг.",
                    primaryScriptType = HandadeulScriptType.HANGUL,
                    secondaryScriptType = HandadeulScriptType.LATIN_CYRILLIC,
                    isBookmarked = false,
                    isHighlighted = false,
                    memoCount = 0,
                    hasVisualMedia = true,
                    relatedSermonCount = 0,
                ),
            )
        } else {
            listOf(
                BibleVerseUiModel(
                    verseNumber = 1,
                    primaryText = "태초에 하나님이 천지를 창조하시니라",
                    secondaryText = "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.",
                    primaryScriptType = HandadeulScriptType.HANGUL,
                    secondaryScriptType = HandadeulScriptType.LATIN_CYRILLIC,
                    isBookmarked = true,
                    isHighlighted = false,
                    memoCount = 0,
                    hasVisualMedia = false,
                    relatedSermonCount = 1,
                ),
                BibleVerseUiModel(
                    verseNumber = 2,
                    primaryText = "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라",
                    secondaryText = "Газар нь хэлбэржээгүй, хоосон төдийгүй оёоргүй гүний гадаргууд харанхуй бүрхэж байлаа.",
                    primaryScriptType = HandadeulScriptType.HANGUL,
                    secondaryScriptType = HandadeulScriptType.LATIN_CYRILLIC,
                    isBookmarked = false,
                    isHighlighted = true,
                    memoCount = 1,
                    hasVisualMedia = false,
                    relatedSermonCount = 0,
                ),
            )
        },
        memos = emptyList(),
    )
}

@Preview
@Composable
private fun BibleScreenLightPreview() {
    HandadeulTheme(darkTheme = false) {
        BibleScreen(
            uiState = BibleUiState.Success(previewBibleContent()),
            isWorshipMode = false,
            worshipScriptureScale = 1.0f,
            onToggleWorshipMode = {},
            onOpenPassage = { _, _, _ -> },
            onPreviousChapter = {},
            onNextChapter = {},
            onToggleVerseSelection = {},
            onClearSelection = {},
            onToggleBookmarkSelected = {},
            onToggleHighlightSelected = {},
            onSaveMemoForSelected = {},
            onBuildCopyTextForSelected = { null },
            onIncreaseFontScale = {},
            onDecreaseFontScale = {},
            onTranslationClicked = {},
            onQuickJumpQueryChanged = {},
            onRequestVerseNumbers = { _, _ -> },
            onOpenSheet = { _, _ -> },
            onDismissSheet = {},
            onSwitchIntroLanguage = {},
            onClearSnackbar = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun BibleScreenDarkWorshipExodusPreview() {
    HandadeulTheme(darkTheme = true) {
        BibleScreen(
            uiState = BibleUiState.Success(previewBibleContent(bookId = 2, chapter = 25)),
            isWorshipMode = true,
            worshipScriptureScale = 1.15f,
            onToggleWorshipMode = {},
            onOpenPassage = { _, _, _ -> },
            onPreviousChapter = {},
            onNextChapter = {},
            onToggleVerseSelection = {},
            onClearSelection = {},
            onToggleBookmarkSelected = {},
            onToggleHighlightSelected = {},
            onSaveMemoForSelected = {},
            onBuildCopyTextForSelected = { null },
            onIncreaseFontScale = {},
            onDecreaseFontScale = {},
            onTranslationClicked = {},
            onQuickJumpQueryChanged = {},
            onRequestVerseNumbers = { _, _ -> },
            onOpenSheet = { _, _ -> },
            onDismissSheet = {},
            onSwitchIntroLanguage = {},
            onClearSnackbar = {},
            onRetry = {},
        )
    }
}
