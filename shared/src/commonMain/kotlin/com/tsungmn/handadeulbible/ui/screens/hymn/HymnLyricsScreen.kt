package com.tsungmn.handadeulbible.ui.screens.hymn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.hymn.HymnLyricsExpander
import com.tsungmn.handadeulbible.domain.hymn.HymnLyricsSection
import com.tsungmn.handadeulbible.domain.hymn.HymnLyricsSectionKind
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_chevron_backward
import handadeul_bible.shared.generated.resources.ic_chevron_forward
import handadeul_bible.shared.generated.resources.ic_content_copy
import handadeul_bible.shared.generated.resources.ic_pause
import handadeul_bible.shared.generated.resources.ic_play_arrow
import handadeul_bible.shared.generated.resources.ic_text_decrease
import handadeul_bible.shared.generated.resources.ic_text_increase
import org.jetbrains.compose.resources.painterResource

/**
 * Phase 6.2 몰입형 큰 글씨 가사 뷰어 & 무테 메모 (Depth-1)
 * - 상단 바 제목 잘림 제거(`가사` 고정) + 본문 내 전체 곡 제목/성구/컴팩트 `A- A+` 필 배치
 * - 절별 카드 분리(`Noto Serif`) + 밑줄 없는 깔끔한 무테 `내 메모` 입력 영역
 */
@Composable
fun HymnLyricsScreen(
    uiState: HymnUiState,
    onAdjustFontScale: (Float) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenSheetViewer: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val clipboardManager = LocalClipboardManager.current
    val hymn = uiState.currentHymn
    var noteDraft by remember(hymn?.id) {
        mutableStateOf(hymn?.id?.let { uiState.notesByHymnId[it] }.orEmpty())
    }

    PlatformBackHandler(enabled = true) { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .navigationBarsPadding(),
    ) {
        HandadeulTopBar(
            title = "가사",
            onNavigateBack = onNavigateBack,
            actions = {
                IconButton(
                    onClick = {
                        hymn?.let {
                            val linearText = HymnLyricsExpander.formatLinearPlainText(it.lyrics)
                            clipboardManager.setText(
                                AnnotatedString("${it.formattedNumber} ${it.title}\n\n$linearText"),
                            )
                        }
                    },
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_content_copy),
                        contentDescription = "가사 복사",
                        tint = colorScheme.onBackground,
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                    )
                }
            },
        )

        if (hymn != null) {
            val baseStyle = HandadeulTheme.scriptureTypography.scriptureTitle
            val scaledStyle = baseStyle.copy(
                fontSize = baseStyle.fontSize * uiState.lyricsFontScale,
                lineHeight = baseStyle.lineHeight * uiState.lyricsFontScale * 1.35f,
            )
            val sections = remember(hymn.lyrics) {
                HymnLyricsExpander.expandLinear(hymn.lyrics)
            }

            AdaptiveContentContainer(
                maxWidth = HandadeulSizes.readableMaxWidth,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding(),
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = HandadeulSpacing.screenHorizontal,
                        vertical = HandadeulSpacing.md,
                    ),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
            ) {
                // 전체 제목 헤더 + 컴팩트 A- / A+ 필
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                    ) {
                        val metaLabel = buildString {
                            append(hymn.formattedNumber)
                            if (!hymn.referenceVerse.isNullOrBlank()) {
                                append(" · ")
                                append(hymn.referenceVerse)
                            }
                        }
                        Text(
                            text = metaLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.primary,
                        )
                        Text(
                            text = hymn.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colorScheme.onBackground,
                        )
                    }

                    CompositionLocalProvider(
                        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                    ) {
                        Surface(
                            shape = HandadeulRadii.Pill,
                            color = colorScheme.surface,
                            border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                            tonalElevation = HandadeulElevation.flat,
                            shadowElevation = HandadeulElevation.flat,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onAdjustFontScale(-0.10f) },
                                    modifier = Modifier.size(HandadeulSizes.compactSwatchTouchSize),
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_text_decrease),
                                        contentDescription = "글자 작게",
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(HandadeulSizes.iconInline),
                                    )
                                }
                                IconButton(
                                    onClick = { onAdjustFontScale(0.10f) },
                                    modifier = Modifier.size(HandadeulSizes.compactSwatchTouchSize),
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_text_increase),
                                        contentDescription = "글자 크게",
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(HandadeulSizes.iconInline),
                                    )
                                }
                            }
                        }
                    }
                }

                // 실제 예배 부르는 순서대로 선형 전개 (1절 → 후렴 → 2절 → 후렴 → 아멘)
                sections.forEach { section ->
                    LinearLyricsSectionItem(
                        section = section,
                        bodyStyle = scaledStyle,
                    )
                }

                Spacer(modifier = Modifier.height(HandadeulSpacing.xs))

                // 무테(borderless) 간단한 내 메모 영역 (설교 노트와 동일한 톤)
                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "내 메모",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onBackground,
                        )
                        Text(
                            text = "자동 저장",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                            color = extendedColors.textMuted,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = HandadeulSizes.sermonNoteMinHeight)
                            .background(
                                color = extendedColors.surfaceSubtle,
                                shape = RoundedCornerShape(HandadeulRadii.md),
                            )
                            .padding(HandadeulSpacing.md),
                    ) {
                        if (noteDraft.isEmpty()) {
                            Text(
                                text = "코드 진행, 반주 팁, 묵상 등을 자유롭게 남겨보세요.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = extendedColors.textMuted,
                            )
                        }
                        BasicTextField(
                            value = noteDraft,
                            onValueChange = { updated ->
                                noteDraft = updated
                                onSaveNote(hymn.id, updated)
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            }
        }

        // 하단 컴팩트 컨트롤 스트립
        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = colorScheme.outlineVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorScheme.surface)
                .horizontalSafeDrawingPadding()
                .padding(
                    horizontal = HandadeulSpacing.screenHorizontal,
                    vertical = HandadeulSpacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_chevron_backward),
                        contentDescription = "이전 곡",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                    )
                }
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = colorScheme.primaryContainer,
                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.primary.copy(alpha = 0.35f)),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                    modifier = Modifier.size(HandadeulSizes.hymnMiniPlayButtonSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(
                                if (uiState.isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow,
                            ),
                            contentDescription = if (uiState.isPlaying) "일시정지" else "재생",
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                        )
                    }
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_chevron_forward),
                        contentDescription = "다음 곡",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                    )
                }
            }
            ClipChip(
                text = "악보 확대",
                selected = false,
                onClick = onOpenSheetViewer,
            )
        }
    }
}

@Composable
private fun LinearLyricsSectionItem(
    section: HymnLyricsSection,
    bodyStyle: androidx.compose.ui.text.TextStyle,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    when (section.kind) {
        HymnLyricsSectionKind.VERSE -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HandadeulRadii.lg),
                color = colorScheme.surface,
                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HandadeulSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    if (section.label.isNotEmpty()) {
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.primary,
                        )
                    }
                    Text(
                        text = section.body,
                        style = bodyStyle,
                        color = colorScheme.onSurface,
                    )
                }
            }
        }

        HymnLyricsSectionKind.REFRAIN -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(HandadeulRadii.lg),
                color = colorScheme.primaryContainer.copy(alpha = 0.50f),
                border = BorderStroke(
                    HandadeulBorders.defaultWidth,
                    colorScheme.primary.copy(alpha = 0.30f),
                ),
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HandadeulSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                ) {
                    Surface(
                        shape = HandadeulRadii.Pill,
                        color = colorScheme.surface,
                        border = BorderStroke(
                            HandadeulBorders.defaultWidth,
                            colorScheme.primary.copy(alpha = 0.35f),
                        ),
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary,
                            modifier = Modifier.padding(
                                horizontal = HandadeulSpacing.sm,
                                vertical = HandadeulSpacing.xxs,
                            ),
                        )
                    }
                    Text(
                        text = section.body,
                        style = bodyStyle,
                        color = colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
