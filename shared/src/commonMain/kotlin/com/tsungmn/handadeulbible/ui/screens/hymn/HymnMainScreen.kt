package com.tsungmn.handadeulbible.ui.screens.hymn

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.domain.hymn.HymnLyricsExpander
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.domain.model.HymnPlaylist
import com.tsungmn.handadeulbible.domain.model.HymnSheetDarkStyle
import com.tsungmn.handadeulbible.domain.model.HymnSleepTimerOption
import com.tsungmn.handadeulbible.domain.model.HymnUserRecord
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulErrorState
import com.tsungmn.handadeulbible.ui.components.HandadeulSkeletonCard
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulToastData
import com.tsungmn.handadeulbible.ui.components.HandadeulToastHost
import com.tsungmn.handadeulbible.ui.components.LocalBottomChromeInset
import com.tsungmn.handadeulbible.ui.components.LocalMiniPlayerInset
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
import handadeul_bible.shared.generated.resources.ic_check
import handadeul_bible.shared.generated.resources.ic_check_small
import handadeul_bible.shared.generated.resources.ic_chevron_backward
import handadeul_bible.shared.generated.resources.ic_chevron_forward
import handadeul_bible.shared.generated.resources.ic_dark_mode
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_kid_star
import handadeul_bible.shared.generated.resources.ic_kid_star_filled
import handadeul_bible.shared.generated.resources.ic_music_note
import handadeul_bible.shared.generated.resources.ic_pause
import handadeul_bible.shared.generated.resources.ic_play_arrow
import handadeul_bible.shared.generated.resources.ic_search
import handadeul_bible.shared.generated.resources.ic_share
import handadeul_bible.shared.generated.resources.ic_swap_horiz
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

/**
 * Phase 6.2 Spotify 스타일 찬양 메인 화면 (Depth-0 `찬양` 탭)
 * - 상단 바에 1탭 `보관함(좋아요·플레이리스트)` 버튼 제공
 * - 아웃라인↔채움 별(좋아요), `+` 플레이리스트 담기 시트, 취침 타이머 앵커 메뉴, 순수 가사 미리보기
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HymnMainScreen(
    uiState: HymnUiState,
    isDarkTheme: Boolean,
    isMiniPlayerVisible: Boolean,
    scrollToTopTrigger: Int = 0,
    onMainPlayerVisibilityChanged: (Boolean) -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPlaylist: (String) -> Unit = {},
    onOpenSheetViewer: () -> Unit,
    onOpenLyrics: () -> Unit,
    onSelectHymn: (String, Boolean) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleLyricMode: () -> Unit,
    onSetSleepTimer: (HymnSleepTimerOption) -> Unit = {},
    onToggleFavorite: (String) -> Unit,
    onCreatePlaylist: (String, String?) -> String? = { _, _ -> null },
    onToggleHymnInPlaylist: (String, String) -> Boolean = { _, _ -> false },
    onToggleDarkSheetStyle: () -> Unit,
    onSavePersonalHymn: (String, String, String) -> Unit,
    onDeletePersonalHymn: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomChromeInset = LocalBottomChromeInset.current
    val miniPlayerInset = LocalMiniPlayerInset.current
    val scrollState = rememberScrollState()
    val rightScrollState = rememberScrollState()

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            scrollState.scrollTo(0)
            rightScrollState.scrollTo(0)
        }
    }

    var transportBottomPx by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val isMainPlayerVisible by remember {
        derivedStateOf { scrollState.value < transportBottomPx }
    }

    LaunchedEffect(isMainPlayerVisible) {
        onMainPlayerVisibilityChanged(isMainPlayerVisible)
    }
    DisposableEffect(Unit) {
        onDispose { onMainPlayerVisibilityChanged(false) }
    }

    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
    var showCreatePlaylistSheet by remember { mutableStateOf(false) }
    var showSleepMenu by remember { mutableStateOf(false) }
    var showPersonalComposer by remember { mutableStateOf(false) }
    var personalTitle by remember { mutableStateOf("") }
    var personalUrl by remember { mutableStateOf("") }
    var personalNote by remember { mutableStateOf("") }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2_000L)
            toastMessage = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(extendedColors.backgroundTinted),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 상단 바: < > 장 이동 + 검색 필 + 1탭 좋아요/플레이리스트 버튼
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .horizontalSafeDrawingPadding()
                    .padding(
                        horizontal = HandadeulSpacing.screenHorizontal,
                        vertical = HandadeulSpacing.sm,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                Surface(
                    onClick = onPrevious,
                    shape = CircleShape,
                    color = colorScheme.surface,
                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                    modifier = Modifier.size(HandadeulSizes.hymnSearchBarHeight),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_chevron_backward),
                            contentDescription = "이전 찬송",
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                        )
                    }
                }
                Surface(
                    onClick = onNext,
                    shape = CircleShape,
                    color = colorScheme.surface,
                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                    modifier = Modifier.size(HandadeulSizes.hymnSearchBarHeight),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_chevron_forward),
                            contentDescription = "다음 찬송",
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                        )
                    }
                }
                Surface(
                    onClick = onOpenSearch,
                    shape = HandadeulRadii.Pill,
                    color = colorScheme.surface,
                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                    modifier = Modifier
                        .weight(1f)
                        .height(HandadeulSizes.hymnSearchBarHeight),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = HandadeulSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                    ) {
                        Text(
                            text = "무슨 찬송 듣고 싶으세요?",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
                            color = extendedColors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            painter = painterResource(Res.drawable.ic_search),
                            contentDescription = "찬송 검색",
                            tint = extendedColors.textMuted,
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                        )
                    }
                }
                Surface(
                    onClick = onOpenFavorites,
                    shape = CircleShape,
                    color = colorScheme.surface,
                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                    modifier = Modifier.size(HandadeulSizes.hymnSearchBarHeight),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(
                                if (uiState.favoriteIds.isNotEmpty()) {
                                    Res.drawable.ic_kid_star_filled
                                } else {
                                    Res.drawable.ic_kid_star
                                },
                            ),
                            contentDescription = "좋아요 및 플레이리스트",
                            tint = if (uiState.favoriteIds.isNotEmpty()) {
                                colorScheme.primary
                            } else {
                                colorScheme.onSurface
                            },
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                        )
                    }
                }
            }

            val currentHymn = uiState.currentHymn
            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalSafeDrawingPadding()
                            .padding(horizontal = HandadeulSpacing.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                    ) {
                        HandadeulSkeletonCard(height = HandadeulSizes.hymnHeroCardMinHeight)
                        HandadeulSkeletonCard(height = HandadeulSizes.hymnLyricsPreviewMinHeight)
                    }
                }

                uiState.errorMessage != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalSafeDrawingPadding()
                            .padding(horizontal = HandadeulSpacing.screenHorizontal),
                        contentAlignment = Alignment.Center,
                    ) {
                        HandadeulErrorState(
                            title = "찬송가를 불러오지 못했어요",
                            description = uiState.errorMessage,
                            onRetry = onRetry,
                        )
                    }
                }

                currentHymn == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalSafeDrawingPadding()
                            .padding(horizontal = HandadeulSpacing.screenHorizontal),
                        contentAlignment = Alignment.Center,
                    ) {
                        HandadeulEmptyState(
                            iconRes = Res.drawable.ic_music_note,
                            title = "등록된 찬송가가 없어요",
                            description = "잠시 후 다시 시도하거나 찬양 링크를 추가해 보세요.",
                            actionText = "다시 불러오기",
                            onActionClick = onRetry,
                        )
                    }
                }

                else -> {
                    val isFavorite = currentHymn.id in uiState.favoriteIds
                    val bottomPadding = navBarBottom + bottomChromeInset + HandadeulSpacing.xl + miniPlayerInset
                    val favoriteShelfItems = remember(uiState.favoriteHymns) { uiState.favoriteHymns.take(10) }
                    val recentShelfItems = remember(uiState.recentHymns) { uiState.recentHymns.take(10) }
                    val previewLines = remember(currentHymn.lyrics) {
                        HymnLyricsExpander.extractPreviewLines(currentHymn.lyrics, maxLines = 4)
                    }

                    val heroAndTransportPane: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg)) {
                            // 히어로 악보 카드 (비겹침 전용 푸터)
                            HymnSheetPreviewCard(
                                hymn = currentHymn,
                                isDarkTheme = isDarkTheme,
                                darkSheetStyle = uiState.darkSheetStyle,
                                compact = true,
                                footer = {
                                    CompositionLocalProvider(
                                        LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = HandadeulSpacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            if (isDarkTheme) {
                                                Surface(
                                                    onClick = onToggleDarkSheetStyle,
                                                    shape = HandadeulRadii.Pill,
                                                    color = colorScheme.surface.copy(alpha = 0.85f),
                                                    border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                                                    tonalElevation = HandadeulElevation.flat,
                                                    shadowElevation = HandadeulElevation.flat,
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(
                                                            horizontal = HandadeulSpacing.sm,
                                                            vertical = HandadeulSpacing.xs,
                                                        ),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(Res.drawable.ic_dark_mode),
                                                            contentDescription = null,
                                                            tint = colorScheme.primary,
                                                            modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                                                        )
                                                        Text(
                                                            text = uiState.darkSheetStyle.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colorScheme.onSurface,
                                                        )
                                                    }
                                                }
                                            } else {
                                                Box(modifier = Modifier.size(HandadeulElevation.flat))
                                            }

                                            Text(
                                                text = "탭하여 악보 확대",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                color = resolveSheetPalette(isDarkTheme, uiState.darkSheetStyle).inkMuted,
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = HandadeulSizes.hymnHeroCardMinHeight)
                                    .clip(RoundedCornerShape(HandadeulRadii.lg))
                                    .clickable(role = Role.Button, onClick = onOpenSheetViewer),
                            )

                            // 제목 + 공유 / 좋아요(outlined↔filled) / 플레이리스트 담기(+) + 트랜스포트
                            Column(
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    transportBottomPx = coords.positionInParent().y + coords.size.height
                                },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentHymn.formattedNumber,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = extendedColors.textMuted,
                                        )
                                        Text(
                                            text = currentHymn.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = colorScheme.onBackground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val linearText = HymnLyricsExpander.formatLinearPlainText(currentHymn.lyrics)
                                            val shareText = buildString {
                                                appendLine("${currentHymn.formattedNumber} ${currentHymn.title}")
                                                if (!currentHymn.referenceVerse.isNullOrBlank()) {
                                                    appendLine("(${currentHymn.referenceVerse})")
                                                }
                                                appendLine()
                                                append(linearText)
                                            }
                                            clipboardManager.setText(AnnotatedString(shareText))
                                            toastMessage = "가사를 복사했어요."
                                        },
                                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_share),
                                            contentDescription = "가사 복사",
                                            tint = colorScheme.onBackground,
                                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onToggleFavorite(currentHymn.id)
                                            toastMessage = if (isFavorite) {
                                                "좋아요에서 해제했어요."
                                            } else {
                                                "좋아요에 추가했어요."
                                            }
                                        },
                                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                if (isFavorite) {
                                                    Res.drawable.ic_kid_star_filled
                                                } else {
                                                    Res.drawable.ic_kid_star
                                                },
                                            ),
                                            contentDescription = if (isFavorite) "좋아요 해제" else "좋아요",
                                            tint = if (isFavorite) colorScheme.primary else extendedColors.textMuted,
                                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                                        )
                                    }
                                    IconButton(
                                        onClick = { showAddToPlaylistSheet = true },
                                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_add),
                                            contentDescription = "플레이리스트에 담기",
                                            tint = colorScheme.onBackground,
                                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                                        )
                                    }
                                }

                                // 진행 슬라이더
                                Column {
                                    Slider(
                                        value = uiState.positionMs.toFloat(),
                                        onValueChange = { onSeekTo(it.toLong()) },
                                        valueRange = 0f..uiState.durationMs.toFloat().coerceAtLeast(1f),
                                        colors = SliderDefaults.colors(
                                            thumbColor = colorScheme.primary,
                                            activeTrackColor = colorScheme.primary,
                                            inactiveTrackColor = colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = formatHymnTime(uiState.positionMs),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                            color = extendedColors.textMuted,
                                        )
                                        Text(
                                            text = uiState.sleepRemainingLabel?.let { "취침 $it" }
                                                ?: formatHymnTime(uiState.durationMs),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                            color = if (uiState.sleepRemainingLabel != null) {
                                                colorScheme.primary
                                            } else {
                                                extendedColors.textMuted
                                            },
                                        )
                                    }
                                }

                                // 5버튼 트랜스포트 바 (셔플 / 이전 / ▶ / 다음 / 취침 타이머 메뉴)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    IconButton(
                                        onClick = onToggleShuffle,
                                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_swap_horiz),
                                            contentDescription = "셔플",
                                            tint = if (uiState.isShuffleEnabled) {
                                                colorScheme.primary
                                            } else {
                                                extendedColors.textMuted
                                            },
                                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                                        )
                                    }
                                    IconButton(
                                        onClick = onPrevious,
                                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_chevron_backward),
                                            contentDescription = "이전 곡",
                                            tint = colorScheme.onBackground,
                                            modifier = Modifier.size(HandadeulSizes.iconChrome),
                                        )
                                    }
                                    Surface(
                                        onClick = onTogglePlayPause,
                                        shape = CircleShape,
                                        color = colorScheme.surface,
                                        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                        modifier = Modifier.size(HandadeulSizes.hymnPlayButtonSize),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(
                                                    if (uiState.isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow,
                                                ),
                                                contentDescription = if (uiState.isPlaying) "일시정지" else "재생",
                                                tint = colorScheme.onSurface,
                                                modifier = Modifier.size(HandadeulSizes.iconChrome),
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
                                            tint = colorScheme.onBackground,
                                            modifier = Modifier.size(HandadeulSizes.iconChrome),
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { showSleepMenu = true },
                                            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_alarm),
                                                contentDescription = "취침 타이머 (${uiState.sleepTimer.label})",
                                                tint = if (uiState.sleepTimer != HymnSleepTimerOption.OFF) {
                                                    colorScheme.primary
                                                } else {
                                                    extendedColors.textMuted
                                                },
                                                modifier = Modifier.size(HandadeulSizes.iconDefault),
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showSleepMenu,
                                            onDismissRequest = { showSleepMenu = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "취침 타이머 (자동 정지)",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = extendedColors.textMuted,
                                                    )
                                                },
                                                enabled = false,
                                                onClick = {},
                                            )
                                            HorizontalDivider(
                                                thickness = HandadeulBorders.defaultWidth,
                                                color = extendedColors.divider,
                                            )
                                            HymnSleepTimerOption.entries.forEach { option ->
                                                val label = when (option) {
                                                    HymnSleepTimerOption.OFF -> "사용 안 함"
                                                    HymnSleepTimerOption.MIN_15 -> "15분 뒤 멈춤"
                                                    HymnSleepTimerOption.MIN_30 -> "30분 뒤 멈춤"
                                                    HymnSleepTimerOption.MIN_60 -> "60분 뒤 멈춤"
                                                }
                                                val isSelected = uiState.sleepTimer == option
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = label,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                                                        )
                                                    },
                                                    trailingIcon = if (isSelected) {
                                                        {
                                                            Icon(
                                                                painter = painterResource(Res.drawable.ic_check_small),
                                                                contentDescription = null,
                                                                tint = colorScheme.primary,
                                                                modifier = Modifier.size(HandadeulSizes.iconInline),
                                                            )
                                                        }
                                                    } else {
                                                        null
                                                    },
                                                    onClick = {
                                                        showSleepMenu = false
                                                        onSetSleepTimer(option)
                                                        toastMessage = if (option == HymnSleepTimerOption.OFF) {
                                                            "취침 타이머를 껐어요."
                                                        } else {
                                                            "${option.label} 뒤 재생을 멈출게요."
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }

                                // 멜로디 ↔ 가사 전환 칩
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = HandadeulSpacing.xs),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ClipChip(
                                        text = if (uiState.isWithLyricsMode) "가사 포함 재생" else "멜로디만 재생",
                                        selected = uiState.isWithLyricsMode,
                                        onClick = onToggleLyricMode,
                                    )
                                }
                            }
                        }
                    }

                    val lyricsAndShelvesPane: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg)) {
                            // Spotify 스타일 가사 미리보기 카드 ("1.", "후렴." 등 접두어 없는 순수 가사)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = HandadeulSizes.hymnLyricsPreviewMinHeight),
                                shape = RoundedCornerShape(HandadeulRadii.lg),
                                color = colorScheme.primaryContainer,
                                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.primary.copy(alpha = 0.25f)),
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(HandadeulSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                                ) {
                                    Text(
                                        text = "가사 미리보기",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.80f),
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                        val lineBase = MaterialTheme.typography.titleMedium
                                        previewLines.forEachIndexed { idx, line ->
                                            Text(
                                                text = line,
                                                style = lineBase.copy(
                                                    fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                                                    lineHeight = lineBase.lineHeight * 1.25f,
                                                ),
                                                color = if (idx == 0) {
                                                    colorScheme.onPrimaryContainer
                                                } else {
                                                    colorScheme.onPrimaryContainer.copy(alpha = 0.86f)
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = onOpenLyrics,
                                        shape = HandadeulRadii.Pill,
                                        color = colorScheme.surface,
                                        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
                                        tonalElevation = HandadeulElevation.flat,
                                        shadowElevation = HandadeulElevation.flat,
                                    ) {
                                        Text(
                                            text = "가사 표시하기",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colorScheme.onSurface,
                                            modifier = Modifier.padding(
                                                horizontal = HandadeulSpacing.md,
                                                vertical = HandadeulSpacing.sm,
                                            ),
                                        )
                                    }
                                }
                            }

                            // 좋아요 섹션
                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "좋아요",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "모두 표시",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = extendedColors.textMuted,
                                        modifier = Modifier
                                            .clip(HandadeulRadii.Chip)
                                            .clickable(onClick = onOpenFavorites)
                                            .padding(horizontal = HandadeulSpacing.xs, vertical = HandadeulSpacing.xxs),
                                    )
                                }
                                if (favoriteShelfItems.isEmpty()) {
                                    Text(
                                        text = "마음에 드는 찬송가의 별 아이콘을 눌러 모아보세요.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extendedColors.textMuted,
                                    )
                                } else {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                        contentPadding = PaddingValues(end = HandadeulSpacing.xs),
                                    ) {
                                        items(
                                            items = favoriteShelfItems,
                                            key = { it.id },
                                            contentType = { "favorite_hymn_card" },
                                        ) { hymn ->
                                            HymnHorizontalCard(
                                                hymn = hymn,
                                                isDarkTheme = isDarkTheme,
                                                darkSheetStyle = uiState.darkSheetStyle,
                                                onClick = { onSelectHymn(hymn.id, false) },
                                            )
                                        }
                                    }
                                }
                            }

                            // 내 플레이리스트 섹션
                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "내 플레이리스트",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colorScheme.onBackground,
                                    )
                                    ClipChip(
                                        text = "+ 만들기",
                                        selected = false,
                                        onClick = { showCreatePlaylistSheet = true },
                                    )
                                }
                                if (uiState.playlists.isEmpty()) {
                                    Text(
                                        text = "예배 순서나 주제별로 찬송가를 묶어보세요.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extendedColors.textMuted,
                                    )
                                } else {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                        contentPadding = PaddingValues(end = HandadeulSpacing.xs),
                                    ) {
                                        items(
                                            items = uiState.playlists,
                                            key = { it.id },
                                            contentType = { "playlist_summary_card" },
                                        ) { playlist ->
                                            PlaylistSummaryCard(
                                                playlist = playlist,
                                                onClick = { onOpenPlaylist(playlist.id) },
                                            )
                                        }
                                    }
                                }
                            }

                            // 최근 섹션
                            if (recentShelfItems.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                    Text(
                                        text = "최근",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colorScheme.onBackground,
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                        contentPadding = PaddingValues(end = HandadeulSpacing.xs),
                                    ) {
                                        items(
                                            items = recentShelfItems,
                                            key = { it.id },
                                            contentType = { "recent_hymn_card" },
                                        ) { hymn ->
                                            HymnHorizontalCard(
                                                hymn = hymn,
                                                isDarkTheme = isDarkTheme,
                                                darkSheetStyle = uiState.darkSheetStyle,
                                                onClick = { onSelectHymn(hymn.id, false) },
                                            )
                                        }
                                    }
                                }
                            }

                            // 내 찬양 링크 섹션
                            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "내 찬양 링크",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colorScheme.onBackground,
                                    )
                                    ClipChip(
                                        text = if (showPersonalComposer) "닫기" else "+ 추가",
                                        selected = showPersonalComposer,
                                        onClick = { showPersonalComposer = !showPersonalComposer },
                                    )
                                }

                                AnimatedVisibility(visible = showPersonalComposer) {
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
                                                .padding(HandadeulSpacing.md),
                                            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                                        ) {
                                            HandadeulTextField(
                                                value = personalTitle,
                                                onValueChange = { personalTitle = it },
                                                placeholder = "찬양 제목",
                                                compact = true,
                                            )
                                            HandadeulTextField(
                                                value = personalUrl,
                                                onValueChange = { personalUrl = it },
                                                placeholder = "YouTube · Spotify 링크 (선택)",
                                                compact = true,
                                            )
                                            HandadeulTextField(
                                                value = personalNote,
                                                onValueChange = { personalNote = it },
                                                placeholder = "간단 메모 (선택)",
                                                compact = true,
                                            )
                                            HandadeulButton(
                                                text = "저장하기",
                                                onClick = {
                                                    if (personalTitle.isNotBlank()) {
                                                        onSavePersonalHymn(personalTitle, personalUrl, personalNote)
                                                        personalTitle = ""
                                                        personalUrl = ""
                                                        personalNote = ""
                                                        showPersonalComposer = false
                                                        toastMessage = "찬양 링크를 저장했어요."
                                                    }
                                                },
                                                enabled = personalTitle.isNotBlank(),
                                                variant = HandadeulButtonVariant.Confirm,
                                                compactShape = true,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }

                                if (uiState.personalItems.isEmpty() && !showPersonalComposer) {
                                    Text(
                                        text = "자주 부르는 찬양의 YouTube·Spotify 링크를 모아둘 수 있어요.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extendedColors.textMuted,
                                    )
                                } else if (uiState.personalItems.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                                        uiState.personalItems.forEach { item ->
                                            PersonalHymnRow(
                                                record = item,
                                                onOpenLink = { url ->
                                                    runCatching { uriHandler.openUri(url) }
                                                },
                                                onDelete = { onDeletePersonalHymn(item.id) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .horizontalSafeDrawingPadding(),
                    ) {
                        val isWideHymn = maxWidth >= HandadeulSizes.adaptiveWideBreakpoint
                        if (isWideHymn) {
                            AdaptiveContentContainer(
                                maxWidth = HandadeulSizes.dashboardMaxWidth,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = HandadeulSpacing.screenHorizontal),
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(0.5f)
                                            .fillMaxHeight()
                                            .verticalScroll(scrollState)
                                            .padding(bottom = bottomPadding),
                                    ) {
                                        heroAndTransportPane()
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(0.5f)
                                            .fillMaxHeight()
                                            .verticalScroll(rightScrollState)
                                            .padding(bottom = bottomPadding),
                                    ) {
                                        lyricsAndShelvesPane()
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                                    .padding(
                                        start = HandadeulSpacing.screenHorizontal,
                                        end = HandadeulSpacing.screenHorizontal,
                                        bottom = bottomPadding,
                                    ),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
                            ) {
                                heroAndTransportPane()
                                lyricsAndShelvesPane()
                            }
                        }
                    }
                }
            }
        }

        // 즉각 피드백 토스트 (미니 플레이어/하단 바 위)
        HandadeulToastHost(
            toast = toastMessage?.let { HandadeulToastData(message = it) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = HandadeulSpacing.md,
                    end = HandadeulSpacing.md,
                    bottom = bottomChromeInset + navBarBottom + miniPlayerInset + HandadeulSpacing.md,
                ),
        )

        // + 버튼 → 현재 곡을 플레이리스트에 담기
        val activeHymn = uiState.currentHymn
        if (showAddToPlaylistSheet && activeHymn != null) {
            AddToPlaylistBottomSheet(
                hymn = activeHymn,
                playlists = uiState.playlists,
                onDismissRequest = { showAddToPlaylistSheet = false },
                onCreateAndAdd = { cleanName ->
                    val created = onCreatePlaylist(cleanName, activeHymn.id)
                    if (created != null) {
                        showAddToPlaylistSheet = false
                        toastMessage = "'$cleanName'에 담았어요."
                    }
                },
                onTogglePlaylist = { playlist ->
                    val added = onToggleHymnInPlaylist(playlist.id, activeHymn.id)
                    toastMessage = if (added) {
                        "'${playlist.name}'에 담았어요."
                    } else {
                        "'${playlist.name}'에서 뺐어요."
                    }
                },
            )
        }

        // + 만들기 → 새 플레이리스트 만들기 (생성 즉시 상세 화면으로 이동)
        if (showCreatePlaylistSheet) {
            CreatePlaylistBottomSheet(
                onDismissRequest = { showCreatePlaylistSheet = false },
                onCreate = { cleanName ->
                    val created = onCreatePlaylist(cleanName, null)
                    if (created != null) {
                        showCreatePlaylistSheet = false
                        onOpenPlaylist(created)
                    }
                },
            )
        }
    }
}

@Composable
private fun PlaylistSummaryCard(
    playlist: HymnPlaylist,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = colorScheme.surface,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = Modifier.width(HandadeulSizes.hymnThumbCardSize + HandadeulSpacing.lg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_music_note),
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(HandadeulSizes.iconDefault),
            )
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "곡 ${playlist.hymnIds.size}개",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                color = extendedColors.textMuted,
            )
        }
    }
}

@Composable
private fun HymnHorizontalCard(
    hymn: HymnItem,
    isDarkTheme: Boolean,
    darkSheetStyle: HymnSheetDarkStyle,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(HandadeulSizes.hymnThumbCardSize)
            .clip(RoundedCornerShape(HandadeulRadii.md))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        HymnMiniThumbnail(
            hymn = hymn,
            isDarkTheme = isDarkTheme,
            darkSheetStyle = darkSheetStyle,
            size = HandadeulSizes.hymnThumbCardSize,
        )
        Text(
            text = "${hymn.formattedNumber} ${hymn.title}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PersonalHymnRow(
    record: HymnUserRecord,
    onOpenLink: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = colorScheme.surface,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !record.externalUrl.isNullOrBlank()) {
                    record.externalUrl?.let(onOpenLink)
                }
                .padding(
                    start = HandadeulSpacing.md,
                    end = HandadeulSpacing.xs,
                    top = HandadeulSpacing.xs,
                    bottom = HandadeulSpacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.externalTitle.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = record.personalNote ?: record.externalUrl
                if (!meta.isNullOrBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                        color = extendedColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_delete_forever),
                    contentDescription = "삭제",
                    tint = extendedColors.textMuted,
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                )
            }
        }
    }
}

@Preview
@Composable
private fun HymnMainScreenLightPreview() {
    val sample = HymnItem(
        id = "hymn_ko_115",
        number = 115,
        languageCode = "ko",
        title = "기쁘다 구주 오셨네",
        referenceVerse = "눅 2:10",
        lyrics = "1. 기쁘다 구주 오셨네 만백성 맞으라\n온 교회여 다 일어나 다 찬양하여라\n다 찬양하여라 다 찬양 찬양하여라",
    )
    HandadeulTheme(darkTheme = false) {
        HymnMainScreen(
            uiState = HymnUiState(isLoading = false, allHymns = listOf(sample), currentHymnId = sample.id, favoriteIds = setOf(sample.id), recentHymnIds = listOf(sample.id)),
            isDarkTheme = false,
            isMiniPlayerVisible = false,
            onOpenSearch = {},
            onOpenFavorites = {},
            onOpenSheetViewer = {},
            onOpenLyrics = {},
            onSelectHymn = { _, _ -> },
            onPrevious = {},
            onNext = {},
            onTogglePlayPause = {},
            onSeekTo = {},
            onToggleShuffle = {},
            onToggleLyricMode = {},
            onToggleFavorite = {},
            onToggleDarkSheetStyle = {},
            onSavePersonalHymn = { _, _, _ -> },
            onDeletePersonalHymn = {},
            onRetry = {},
        )
    }
}
