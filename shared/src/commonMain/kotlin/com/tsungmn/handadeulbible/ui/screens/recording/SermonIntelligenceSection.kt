package com.tsungmn.handadeulbible.ui.screens.recording

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.tsungmn.handadeulbible.core.audio.LiveSpeechSnapshot
import com.tsungmn.handadeulbible.core.audio.LiveSpeechStatus
import com.tsungmn.handadeulbible.core.audio.OfflineModelStatus
import com.tsungmn.handadeulbible.core.audio.OfflineSttModelInfo
import com.tsungmn.handadeulbible.domain.sermon.LiveTranscriptAggregator
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_check
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_content_copy
import handadeul_bible.shared.generated.resources.ic_edit
import handadeul_bible.shared.generated.resources.ic_graphic_eq
import handadeul_bible.shared.generated.resources.ic_help
import handadeul_bible.shared.generated.resources.ic_keyboard_arrow_down
import handadeul_bible.shared.generated.resources.ic_keyboard_arrow_up
import handadeul_bible.shared.generated.resources.ic_mic
import handadeul_bible.shared.generated.resources.ic_search
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private const val PREVIEW_PARAGRAPH_LIMIT = 4

/**
 * 설교 상세 `설교 전사` 섹션
 * - 상단 고정 액션 바(받아쓰기 · 편집/완료 · 복사 · 검색)로 1시간 장문 설교에서도 스크롤 없이 제어
 * - 문단 타임스탬프 탭 시 설교 오디오 즉시 이동
 * - 기본 4문단 미리보기 + 전체 보기/접기 + 전사 내 검색
 * - 전사에 언급된 성경 본문 1탭 자동 연결 제안
 */
@Composable
fun SermonTranscriptSection(
    sermonId: String,
    sourceLanguageCode: String,
    transcriptText: String,
    speechSnapshot: LiveSpeechSnapshot,
    offlineModelInfo: OfflineSttModelInfo?,
    onToggleDictation: (languageCode: String) -> Unit,
    onTranscriptChange: (String) -> Unit,
    onSeekToTimestamp: (Long) -> Unit,
    onCopyTranscript: (String) -> Unit,
    modifier: Modifier = Modifier,
    activePlaybackPositionMs: Long? = null,
    isAudioPlaying: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    var showHelp by remember(sermonId) { mutableStateOf(false) }
    var isEditMode by remember(sermonId) { mutableStateOf(false) }
    var isExpanded by remember(sermonId) { mutableStateOf(false) }
    var showSearch by remember(sermonId) { mutableStateOf(false) }
    var searchQuery by remember(sermonId) { mutableStateOf("") }
    var transcriptDraft by remember(sermonId) { mutableStateOf(transcriptText) }

    LaunchedEffect(transcriptText) {
        if (transcriptText != transcriptDraft) {
            transcriptDraft = transcriptText
        }
    }

    val isListening = speechSnapshot.status == LiveSpeechStatus.LISTENING
    val parsedParagraphs = remember(transcriptDraft) {
        LiveTranscriptAggregator.parseTimestampedTranscript(transcriptDraft)
    }
    val trimmedQuery = searchQuery.trim()
    val filteredParagraphs = remember(parsedParagraphs, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            parsedParagraphs
        } else {
            parsedParagraphs.filter { p ->
                p.text.contains(trimmedQuery, ignoreCase = true) ||
                    p.timestampLabel?.contains(trimmedQuery) == true
            }
        }
    }
    val displayedParagraphs = if (isExpanded || trimmedQuery.isNotEmpty()) {
        filteredParagraphs
    } else {
        filteredParagraphs.take(PREVIEW_PARAGRAPH_LIMIT)
    }
    val hasHiddenParagraphs = trimmedQuery.isEmpty() && parsedParagraphs.size > PREVIEW_PARAGRAPH_LIMIT
    val activeParagraphIndex = remember(parsedParagraphs, activePlaybackPositionMs, isAudioPlaying) {
        val pos = activePlaybackPositionMs
        if (pos == null || (!isAudioPlaying && pos <= 0L)) {
            null
        } else {
            parsedParagraphs.lastOrNull { p -> p.offsetMs != null && p.offsetMs <= pos }?.index
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        // 외부 섹션 헤더: 제목 + 문단 수 + `?` 도움말
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight)
                .padding(horizontal = HandadeulSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                Text(
                    text = "설교 전사",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onBackground,
                )
                if (parsedParagraphs.isNotEmpty()) {
                    Text(
                        text = "${parsedParagraphs.size}문단",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = colorScheme.primary,
                    )
                }
            }
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
            ) {
                IconButton(
                    onClick = { showHelp = !showHelp },
                    modifier = Modifier.size(HandadeulSizes.passageChipHeight),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_help),
                        contentDescription = "설교 전사 도움말",
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = if (showHelp) colorScheme.primary else extendedColors.textMuted,
                    )
                }
            }
        }

        // 인라인 `?` 도움말 배너
        AnimatedVisibility(
            visible = showHelp,
            enter = expandVertically(
                animationSpec = tween(
                    durationMillis = HandadeulMotion.DurationStandard,
                    easing = HandadeulMotion.EaseOutStrong,
                ),
            ) + fadeIn(
                animationSpec = tween(
                    durationMillis = HandadeulMotion.DurationFast,
                    easing = HandadeulMotion.EaseOutStrong,
                ),
            ),
            exit = shrinkVertically(
                animationSpec = tween(
                    durationMillis = HandadeulMotion.DurationFast,
                    easing = HandadeulMotion.EaseOutStrong,
                ),
            ) + fadeOut(
                animationSpec = tween(
                    durationMillis = HandadeulMotion.DurationFast,
                    easing = HandadeulMotion.EaseOutStrong,
                ),
            ),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HandadeulRadii.md),
                color = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = HandadeulSpacing.md,
                            end = HandadeulSpacing.xs,
                            top = HandadeulSpacing.sm,
                            bottom = HandadeulSpacing.sm,
                        ),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = HandadeulSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    ) {
                        TranscriptHelpBullet("문단 앞 시간(예: 00:42)을 누르면 설교 오디오가 해당 위치로 바로 이동해요.")
                        TranscriptHelpBullet("전사에 언급된 성경 구절은 자동으로 감지되어 위쪽 '연결 본문 구절'에 제안돼요.")
                        if (offlineModelInfo?.status == OfflineModelStatus.READY) {
                            TranscriptHelpBullet("로컬 모델: ${offlineModelInfo.engineName} 준비됨")
                        }
                    }
                    IconButton(
                        onClick = { showHelp = false },
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = "도움말 닫기",
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                            tint = colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        // 메인 전사 카드: 상단 액션 바는 항상 맨 위 고정 (장문에서도 스크롤 불필요)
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
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                CompositionLocalProvider(
                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item(key = "transcript_dictate", contentType = "transcript_action_pill") {
                            CompactActionPill(
                                label = if (isListening) "중지" else "받아쓰기",
                                isPrimary = isListening,
                                leadingIcon = if (isListening) Res.drawable.ic_graphic_eq else Res.drawable.ic_mic,
                                onClick = { onToggleDictation(sourceLanguageCode) },
                            )
                        }
                        item(key = "transcript_edit", contentType = "transcript_action_pill") {
                            CompactActionPill(
                                label = if (isEditMode) "완료" else "편집",
                                isPrimary = isEditMode,
                                leadingIcon = if (isEditMode) Res.drawable.ic_check else Res.drawable.ic_edit,
                                onClick = {
                                    isEditMode = !isEditMode
                                    if (isEditMode) showSearch = false
                                },
                            )
                        }
                        if (transcriptDraft.isNotBlank() && !isEditMode) {
                            item(key = "transcript_copy", contentType = "transcript_action_pill") {
                                CompactActionPill(
                                    label = "복사",
                                    isPrimary = false,
                                    leadingIcon = Res.drawable.ic_content_copy,
                                    onClick = { onCopyTranscript(transcriptDraft) },
                                )
                            }
                        }
                        if (parsedParagraphs.size > 2 && !isEditMode) {
                            item(key = "transcript_search", contentType = "transcript_action_pill") {
                                CompactActionPill(
                                    label = "검색",
                                    isPrimary = showSearch,
                                    leadingIcon = Res.drawable.ic_search,
                                    onClick = {
                                        showSearch = !showSearch
                                        if (!showSearch) searchQuery = ""
                                    },
                                )
                            }
                        }
                        if (hasHiddenParagraphs && isExpanded && !isEditMode) {
                            item(key = "transcript_collapse", contentType = "transcript_action_pill") {
                                CompactActionPill(
                                    label = "접기",
                                    isPrimary = false,
                                    leadingIcon = Res.drawable.ic_keyboard_arrow_up,
                                    onClick = { isExpanded = false },
                                )
                            }
                        }
                    }
                }

                // 실시간 받아쓰기 스트리밍 배너 (인식된 문구와 오류를 분리해 텍스트 유실 방지)
                AnimatedVisibility(
                    visible = isListening ||
                        !speechSnapshot.errorMessage.isNullOrBlank() ||
                        speechSnapshot.fullText.isNotBlank(),
                    enter = expandVertically(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationStandard,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ) + fadeOut(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ),
                ) {
                    val committed = speechSnapshot.committedText.trim()
                    val partial = speechSnapshot.partialText.trim()
                    val hasText = committed.isNotEmpty() || partial.isNotEmpty()
                    val errorMsg = speechSnapshot.errorMessage?.takeIf { it.isNotBlank() }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HandadeulRadii.md),
                            color = if (!hasText && errorMsg != null) {
                                colorScheme.errorContainer
                            } else {
                                colorScheme.primaryContainer
                            },
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Row(
                                modifier = Modifier.padding(HandadeulSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                if (isListening) {
                                    Box(
                                        modifier = Modifier
                                            .size(HandadeulSizes.recordingDotSize)
                                            .clip(CircleShape)
                                            .background(extendedColors.recordingAccent),
                                    )
                                }
                                if (!hasText && errorMsg != null) {
                                    Text(
                                        text = errorMsg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onErrorContainer,
                                    )
                                } else if (!hasText) {
                                    Text(
                                        text = "말씀하시면 여기에 실시간으로 받아씁니다...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onPrimaryContainer,
                                    )
                                } else {
                                    val streamingText = buildAnnotatedString {
                                        if (committed.isNotEmpty()) {
                                            withStyle(SpanStyle(color = colorScheme.onPrimaryContainer)) {
                                                append(committed)
                                            }
                                        }
                                        if (partial.isNotEmpty()) {
                                            if (committed.isNotEmpty()) append(" ")
                                            withStyle(
                                                SpanStyle(
                                                    color = colorScheme.primary,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                            ) {
                                                append(partial)
                                            }
                                        }
                                    }
                                    Text(
                                        text = streamingText,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                        if (hasText && errorMsg != null) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                color = colorScheme.error,
                            )
                        }
                    }
                }

                // 전사 내 검색 바 (세로 정중앙 정렬 · 44dp 컴팩트 높이)
                AnimatedVisibility(
                    visible = showSearch && !isEditMode && parsedParagraphs.isNotEmpty(),
                    enter = expandVertically(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationStandard,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ) + fadeOut(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(HandadeulRadii.md),
                        color = extendedColors.surfaceSubtle,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = HandadeulSizes.timestampComposerMinHeight)
                                .padding(
                                    start = HandadeulSpacing.md,
                                    end = HandadeulSpacing.xs,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_search),
                                contentDescription = null,
                                modifier = Modifier.size(HandadeulSizes.iconInline),
                                tint = extendedColors.textMuted,
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "전사 내용 검색",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extendedColors.textMuted,
                                        maxLines = 1,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                                    cursorBrush = SolidColor(colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (trimmedQuery.isNotEmpty()) {
                                Text(
                                    text = "${filteredParagraphs.size}건",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colorScheme.primary,
                                )
                                CompositionLocalProvider(
                                    LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                ) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(HandadeulSizes.compactPillMinHeight),
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_close),
                                            contentDescription = "검색어 지우기",
                                            modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                            tint = extendedColors.textMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 본문 영역: 편집 모드 / 빈 상태 / 타임스탬프 문단 리더 모드
                if (isEditMode) {
                    InlineEditableBox(
                        value = transcriptDraft,
                        onValueChange = {
                            transcriptDraft = it
                            onTranscriptChange(it)
                        },
                        placeholder = "설교 원문을 받아쓰거나 붙여넣으세요.",
                        singleLine = false,
                    )
                } else if (parsedParagraphs.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                        Text(
                            text = "녹음 중 받아쓴 내용이나 직접 입력한 설교 전사가 여기에 표시돼요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.textMuted,
                        )
                        CompositionLocalProvider(
                            LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                        ) {
                            CompactActionPill(
                                label = "직접 입력",
                                isPrimary = false,
                                leadingIcon = Res.drawable.ic_edit,
                                onClick = { isEditMode = true },
                            )
                        }
                    }
                } else if (trimmedQuery.isNotEmpty() && filteredParagraphs.isEmpty()) {
                    Text(
                        text = "일치하는 내용이 없어요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.textMuted,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md)) {
                        displayedParagraphs.forEachIndexed { idx, paragraph ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    thickness = HandadeulBorders.defaultWidth,
                                    color = extendedColors.divider,
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                if (paragraph.offsetMs != null && paragraph.timestampLabel != null) {
                                    val isActiveParagraph = activeParagraphIndex == paragraph.index
                                    CompositionLocalProvider(
                                        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                    ) {
                                        Surface(
                                            onClick = { onSeekToTimestamp(paragraph.offsetMs) },
                                            shape = HandadeulRadii.Chip,
                                            color = if (isActiveParagraph) {
                                                colorScheme.primary
                                            } else {
                                                colorScheme.primaryContainer
                                            },
                                            tonalElevation = HandadeulElevation.flat,
                                            shadowElevation = HandadeulElevation.flat,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight)
                                                    .padding(
                                                        horizontal = HandadeulSpacing.sm,
                                                        vertical = HandadeulSpacing.xxs,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = paragraph.timestampLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    color = if (isActiveParagraph) {
                                                        colorScheme.onPrimary
                                                    } else {
                                                        colorScheme.onPrimaryContainer
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = paragraph.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = HandadeulSpacing.sm),
                                )
                            }
                        }
                    }

                    if (hasHiddenParagraphs) {
                        Surface(
                            onClick = { isExpanded = !isExpanded },
                            shape = RoundedCornerShape(HandadeulRadii.md),
                            color = extendedColors.surfaceSubtle,
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = HandadeulSizes.utilityBarPillHeight),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = HandadeulSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isExpanded) {
                                            Res.drawable.ic_keyboard_arrow_up
                                        } else {
                                            Res.drawable.ic_keyboard_arrow_down
                                        },
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(HandadeulSizes.iconInline),
                                    tint = colorScheme.primary,
                                )
                                Text(
                                    text = if (isExpanded) {
                                        "접기"
                                    } else {
                                        "전체 보기 (총 ${parsedParagraphs.size}문단)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colorScheme.primary,
                                    modifier = Modifier.padding(start = HandadeulSpacing.xxs),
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
private fun TranscriptHelpBullet(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CompactActionPill(
    label: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    leadingIcon: DrawableResource? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    Surface(
        onClick = onClick,
        shape = HandadeulRadii.Chip,
        color = if (isPrimary) colorScheme.primary else extendedColors.surfaceSubtle,
        contentColor = if (isPrimary) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = HandadeulSizes.compactPillMinHeight)
                .padding(
                    horizontal = HandadeulSpacing.sm,
                    vertical = HandadeulSpacing.xxs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
        ) {
            if (leadingIcon != null) {
                Icon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                    tint = if (isPrimary) colorScheme.onPrimary else colorScheme.primary,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InlineEditableBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val minHeight = if (singleLine) {
        HandadeulSizes.timestampComposerMinHeight
    } else {
        HandadeulSizes.sermonNoteMinHeight
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = extendedColors.surfaceSubtle,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Box(modifier = Modifier.padding(HandadeulSpacing.md)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textMuted,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                cursorBrush = SolidColor(colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = if (singleLine) HandadeulSizes.compactPillMinHeight else minHeight),
            )
        }
    }
}
