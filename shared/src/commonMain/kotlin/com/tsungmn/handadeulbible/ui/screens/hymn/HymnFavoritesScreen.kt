package com.tsungmn.handadeulbible.ui.screens.hymn

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.style.TextOverflow
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.domain.model.HymnPlaylist
import com.tsungmn.handadeulbible.domain.model.HymnSheetDarkStyle
import com.tsungmn.handadeulbible.domain.model.HymnSortOption
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_more_vert
import handadeul_bible.shared.generated.resources.ic_music_note
import handadeul_bible.shared.generated.resources.ic_pause
import handadeul_bible.shared.generated.resources.ic_play_arrow
import handadeul_bible.shared.generated.resources.ic_replay_10
import handadeul_bible.shared.generated.resources.ic_search
import handadeul_bible.shared.generated.resources.ic_swap_horiz
import org.jetbrains.compose.resources.painterResource

private enum class HymnLibraryTab(val label: String) {
    FAVORITES("좋아요"),
    PLAYLISTS("플레이리스트"),
}

/**
 * Phase 6.2 찬양 보관함 (좋아요 + 사용자 플레이리스트, Depth-1)
 * - 상위 탭: 풀-폭 슬라이딩 세그먼트 컨트롤
 * - 하위 정렬: 경량 컴팩트 칩 (상위 탭과 시각적 위계 완전 분리)
 * - 플레이리스트 탭: 목록 중심 + 상단 `+ 만들기` → 공용 생성 바텀시트
 */
@Composable
fun HymnFavoritesScreen(
    uiState: HymnUiState,
    isDarkTheme: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectSort: (HymnSortOption) -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPlayAll: (List<HymnItem>, Boolean) -> Unit,
    onTogglePlayPause: () -> Unit = {},
    onSelectHymn: (String, Boolean) -> Unit,
    onOpenSheetViewer: (String) -> Unit,
    onOpenLyrics: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCreatePlaylist: (String) -> String? = { null },
    onOpenPlaylist: (String) -> Unit = {},
    onDeletePlaylist: (String) -> Unit = {},
    onNavigateBack: () -> Unit,
    miniPlayerContent: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val favorites = uiState.filteredFavorites
    var activeTabName by rememberSaveable { mutableStateOf(HymnLibraryTab.FAVORITES.name) }
    val activeTab = remember(activeTabName) {
        HymnLibraryTab.entries.firstOrNull { it.name == activeTabName } ?: HymnLibraryTab.FAVORITES
    }
    var isSearchOpen by remember { mutableStateOf(false) }
    var showCreatePlaylistSheet by remember { mutableStateOf(false) }

    PlatformBackHandler(enabled = true) {
        if (isSearchOpen) {
            isSearchOpen = false
            onQueryChange("")
        } else {
            onNavigateBack()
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
                title = "찬양 보관함",
                onNavigateBack = {
                    if (isSearchOpen) {
                        isSearchOpen = false
                        onQueryChange("")
                    } else {
                        onNavigateBack()
                    }
                },
                actions = {
                    if (activeTab == HymnLibraryTab.FAVORITES) {
                        IconButton(
                            onClick = {
                                if (isSearchOpen) {
                                    isSearchOpen = false
                                    onQueryChange("")
                                } else {
                                    isSearchOpen = true
                                }
                            },
                            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isSearchOpen) Res.drawable.ic_close else Res.drawable.ic_search,
                                ),
                                contentDescription = if (isSearchOpen) "검색 닫기" else "좋아요 검색",
                                tint = colorScheme.onBackground,
                                modifier = Modifier.size(HandadeulSizes.iconDefault),
                            )
                        }
                    } else {
                        CompositionLocalProvider(
                            LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                        ) {
                            Surface(
                                onClick = { showCreatePlaylistSheet = true },
                                shape = HandadeulRadii.Chip,
                                color = colorScheme.primaryContainer,
                                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.primary),
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                                modifier = Modifier.padding(end = HandadeulSpacing.xs),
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
                                        painter = painterResource(Res.drawable.ic_add),
                                        contentDescription = null,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(HandadeulSizes.iconInline),
                                    )
                                    Text(
                                        text = "만들기",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.primary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                },
            )

            AdaptiveContentContainer(
                maxWidth = HandadeulSizes.readableMaxWidth,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding(),
            ) {
            Column(modifier = Modifier.fillMaxSize()) {
            // 상위 탭: 풀-폭 슬라이딩 세그먼트 컨트롤
            HymnLibrarySegmentedTabs(
                activeTab = activeTab,
                favoritesCount = uiState.favoriteHymns.size,
                playlistsCount = uiState.playlists.size,
                onSelectTab = { next ->
                    if (next != activeTab) {
                        activeTabName = next.name
                        if (next == HymnLibraryTab.PLAYLISTS && isSearchOpen) {
                            isSearchOpen = false
                            onQueryChange("")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = HandadeulSpacing.screenHorizontal,
                        end = HandadeulSpacing.screenHorizontal,
                        top = HandadeulSpacing.xs,
                        bottom = HandadeulSpacing.sm,
                    ),
            )

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    (slideInHorizontally(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationStandard,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    ) { if (forward) it / 4 else -it / 4 } + fadeIn(
                        animationSpec = tween(
                            durationMillis = HandadeulMotion.DurationFast,
                            easing = HandadeulMotion.EaseOutStrong,
                        ),
                    )).togetherWith(
                        slideOutHorizontally(
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationFast,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                        ) { if (forward) -it / 4 else it / 4 } + fadeOut(
                            animationSpec = tween(
                                durationMillis = HandadeulMotion.DurationFast,
                                easing = HandadeulMotion.EaseOutStrong,
                            ),
                        ),
                    )
                },
                label = "hymnLibraryTabContent",
                modifier = Modifier.weight(1f),
            ) { tab ->
                if (tab == HymnLibraryTab.FAVORITES) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(visible = isSearchOpen) {
                            HandadeulTextField(
                                value = uiState.searchQuery,
                                onValueChange = onQueryChange,
                                placeholder = "좋아요 목록 내 번호·제목·초성 검색",
                                compact = true,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalSafeDrawingPadding()
                                    .padding(
                                        start = HandadeulSpacing.screenHorizontal,
                                        end = HandadeulSpacing.screenHorizontal,
                                        bottom = HandadeulSpacing.sm,
                                    ),
                            )
                        }

                        // 헤더: 좋아요 / 곡 N개 + 반복 · 셔플 · 재생
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalSafeDrawingPadding()
                                .padding(
                                    start = HandadeulSpacing.screenHorizontal,
                                    end = HandadeulSpacing.screenHorizontal,
                                    top = HandadeulSpacing.xs,
                                    bottom = HandadeulSpacing.xs,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "좋아요",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colorScheme.onBackground,
                                )
                                Text(
                                    text = "곡 ${favorites.size}개",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extendedColors.textMuted,
                                )
                            }
                            IconButton(
                                onClick = onToggleRepeat,
                                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_replay_10),
                                    contentDescription = "반복",
                                    tint = if (uiState.isRepeatEnabled) colorScheme.primary else extendedColors.textMuted,
                                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                                )
                            }
                            IconButton(
                                onClick = onToggleShuffle,
                                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_swap_horiz),
                                    contentDescription = "셔플",
                                    tint = if (uiState.isShuffleEnabled) colorScheme.primary else extendedColors.textMuted,
                                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                                )
                            }
                            val isFavoritesPlaying = uiState.isPlaying &&
                                uiState.currentHymnId != null &&
                                favorites.any { it.id == uiState.currentHymnId }
                            Surface(
                                onClick = {
                                    if (isFavoritesPlaying) {
                                        onTogglePlayPause()
                                    } else {
                                        onPlayAll(favorites, uiState.isShuffleEnabled)
                                    }
                                },
                                enabled = favorites.isNotEmpty(),
                                shape = CircleShape,
                                color = if (isFavoritesPlaying) colorScheme.primary else colorScheme.surface,
                                border = if (isFavoritesPlaying) {
                                    null
                                } else {
                                    BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
                                },
                                tonalElevation = HandadeulElevation.flat,
                                shadowElevation = HandadeulElevation.flat,
                                modifier = Modifier.size(HandadeulSizes.hymnMiniPlayButtonSize),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(
                                            if (isFavoritesPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow,
                                        ),
                                        contentDescription = if (isFavoritesPlaying) "일시정지" else "전체 재생",
                                        tint = if (isFavoritesPlaying) colorScheme.onPrimary else colorScheme.onSurface,
                                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                                    )
                                }
                            }
                        }

                        // 하위 정렬 바 (상위 세그먼트 탭과 시각적 위계 완전 분리)
                        CompositionLocalProvider(
                            LocalMinimumInteractiveComponentSize provides HandadeulSizes.noMinimumTouchSize,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalSafeDrawingPadding()
                                    .padding(
                                        start = HandadeulSpacing.screenHorizontal,
                                        end = HandadeulSpacing.screenHorizontal,
                                        top = HandadeulSpacing.xs,
                                        bottom = HandadeulSpacing.sm,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                Text(
                                    text = "정렬",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extendedColors.textMuted,
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                                    contentPadding = PaddingValues(end = HandadeulSpacing.xs),
                                ) {
                                    items(
                                        items = HymnSortOption.entries,
                                        key = { it.name },
                                        contentType = { "sort_chip" },
                                    ) { option ->
                                        val isSelected = uiState.favoritesSort == option
                                        Surface(
                                            onClick = { onSelectSort(option) },
                                            shape = HandadeulRadii.Chip,
                                            color = if (isSelected) {
                                                colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            },
                                            border = BorderStroke(
                                                width = HandadeulBorders.defaultWidth,
                                                color = if (isSelected) {
                                                    colorScheme.primary
                                                } else {
                                                    colorScheme.outlineVariant
                                                },
                                            ),
                                            tonalElevation = HandadeulElevation.flat,
                                            shadowElevation = HandadeulElevation.flat,
                                        ) {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                ),
                                                color = if (isSelected) {
                                                    colorScheme.primary
                                                } else {
                                                    extendedColors.textMuted
                                                },
                                                maxLines = 1,
                                                modifier = Modifier.padding(
                                                    horizontal = HandadeulSpacing.sm,
                                                    vertical = HandadeulSpacing.xs,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (favorites.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .horizontalSafeDrawingPadding()
                                    .padding(horizontal = HandadeulSpacing.screenHorizontal),
                                contentAlignment = Alignment.Center,
                            ) {
                                HandadeulEmptyState(
                                    iconRes = Res.drawable.ic_music_note,
                                    title = if (uiState.searchQuery.isNotBlank()) {
                                        "검색 결과가 없어요"
                                    } else {
                                        "좋아요한 찬송가가 없어요"
                                    },
                                    description = if (uiState.searchQuery.isNotBlank()) {
                                        "번호나 제목, 초성으로 다시 검색해보세요."
                                    } else {
                                        "찬송가 화면에서 별 아이콘을 눌러 자주 부르는 곡을 모아보세요."
                                    },
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    horizontal = HandadeulSpacing.screenHorizontal,
                                    vertical = HandadeulSpacing.xs,
                                ),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                            ) {
                                items(
                                    items = favorites,
                                    key = { it.id },
                                    contentType = { "favorite_hymn_row" },
                                ) { hymn ->
                                    FavoriteHymnRow(
                                        hymn = hymn,
                                        isDarkTheme = isDarkTheme,
                                        darkSheetStyle = uiState.darkSheetStyle,
                                        onPlay = { onSelectHymn(hymn.id, true) },
                                        onOpenSheet = { onOpenSheetViewer(hymn.id) },
                                        onOpenLyrics = { onOpenLyrics(hymn.id) },
                                        onRemoveFavorite = { onToggleFavorite(hymn.id) },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // 플레이리스트 탭: 목록 중심 (상시 생성 폼 제거 → 상단 + 만들기로 시트 호출)
                    if (uiState.playlists.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalSafeDrawingPadding()
                                .padding(horizontal = HandadeulSpacing.screenHorizontal),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                            ) {
                                HandadeulEmptyState(
                                    iconRes = Res.drawable.ic_music_note,
                                    title = "만든 플레이리스트가 없어요",
                                    description = "예배 순서나 주제별로 찬송가를 묶어 관리해보세요.",
                                )
                                HandadeulButton(
                                    text = "첫 플레이리스트 만들기",
                                    onClick = { showCreatePlaylistSheet = true },
                                    variant = HandadeulButtonVariant.Confirm,
                                    compactShape = true,
                                    fillWidth = false,
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "총 ${uiState.playlists.size}개",
                                style = MaterialTheme.typography.labelLarge,
                                color = extendedColors.textMuted,
                                modifier = Modifier
                                    .horizontalSafeDrawingPadding()
                                    .padding(
                                        start = HandadeulSpacing.screenHorizontal,
                                        end = HandadeulSpacing.screenHorizontal,
                                        bottom = HandadeulSpacing.xs,
                                    ),
                            )
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    horizontal = HandadeulSpacing.screenHorizontal,
                                    vertical = HandadeulSpacing.xs,
                                ),
                                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                            ) {
                                items(
                                    items = uiState.playlists,
                                    key = { it.id },
                                    contentType = { "playlist_library_row" },
                                ) { playlist ->
                                    val firstHymn = playlist.hymnIds.firstOrNull()?.let { id ->
                                        uiState.allHymns.firstOrNull { it.id == id }
                                    }
                                    PlaylistLibraryRow(
                                        playlist = playlist,
                                        coverHymn = firstHymn,
                                        isDarkTheme = isDarkTheme,
                                        darkSheetStyle = uiState.darkSheetStyle,
                                        onClick = { onOpenPlaylist(playlist.id) },
                                        onDelete = { onDeletePlaylist(playlist.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
            }

            miniPlayerContent()
        }

        if (showCreatePlaylistSheet) {
            CreatePlaylistBottomSheet(
                onDismissRequest = { showCreatePlaylistSheet = false },
                onCreate = { cleanName ->
                    val created = onCreatePlaylist(cleanName)
                    showCreatePlaylistSheet = false
                    if (created != null) {
                        onOpenPlaylist(created)
                    }
                },
            )
        }
    }
}

@Composable
private fun HymnLibrarySegmentedTabs(
    activeTab: HymnLibraryTab,
    favoritesCount: Int,
    playlistsCount: Int,
    onSelectTab: (HymnLibraryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = extendedColors.surfaceSubtle,
        border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant),
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.xxs),
        ) {
            val segmentWidth = maxWidth / 2f
            val thumbOffset by animateDpAsState(
                targetValue = if (activeTab == HymnLibraryTab.FAVORITES) {
                    HandadeulElevation.flat
                } else {
                    segmentWidth
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "hymnLibraryTabThumbOffset",
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffset.roundToPx(), 0) }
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
                val items = listOf(
                    HymnLibraryTab.FAVORITES to "좋아요 ($favoritesCount)",
                    HymnLibraryTab.PLAYLISTS to "플레이리스트 ($playlistsCount)",
                )
                items.forEach { (tab, label) ->
                    val isSelected = activeTab == tab
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                        animationSpec = HandadeulMotion.colorSpec(),
                        label = "hymnLibraryTabLabelColor",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(HandadeulRadii.sm))
                            .clickable { onSelectTab(tab) }
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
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
private fun PlaylistLibraryRow(
    playlist: HymnPlaylist,
    coverHymn: HymnItem?,
    isDarkTheme: Boolean,
    darkSheetStyle: HymnSheetDarkStyle,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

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
                .clickable(onClick = onClick)
                .padding(
                    start = HandadeulSpacing.sm,
                    end = HandadeulSpacing.xs,
                    top = HandadeulSpacing.sm,
                    bottom = HandadeulSpacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            if (coverHymn != null) {
                HymnMiniThumbnail(
                    hymn = coverHymn,
                    isDarkTheme = isDarkTheme,
                    darkSheetStyle = darkSheetStyle,
                    size = HandadeulSizes.hymnListThumbSize,
                )
            } else {
                Surface(
                    modifier = Modifier.size(HandadeulSizes.hymnListThumbSize),
                    shape = RoundedCornerShape(HandadeulRadii.sm),
                    color = extendedColors.surfaceSubtle,
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_music_note),
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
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
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_more_vert),
                        contentDescription = "메뉴",
                        tint = extendedColors.textMuted,
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("열기") },
                        onClick = {
                            menuExpanded = false
                            onClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("삭제") },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteHymnRow(
    hymn: HymnItem,
    isDarkTheme: Boolean,
    darkSheetStyle: HymnSheetDarkStyle,
    onPlay: () -> Unit,
    onOpenSheet: () -> Unit,
    onOpenLyrics: () -> Unit,
    onRemoveFavorite: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(vertical = HandadeulSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
    ) {
        HymnMiniThumbnail(
            hymn = hymn,
            isDarkTheme = isDarkTheme,
            darkSheetStyle = darkSheetStyle,
            size = HandadeulSizes.hymnListThumbSize,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = hymn.formattedNumber,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = extendedColors.textMuted,
            )
            Text(
                text = hymn.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_more_vert),
                    contentDescription = "메뉴",
                    tint = extendedColors.textMuted,
                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("재생") },
                    onClick = {
                        menuExpanded = false
                        onPlay()
                    },
                )
                DropdownMenuItem(
                    text = { Text("악보 확대 보기") },
                    onClick = {
                        menuExpanded = false
                        onOpenSheet()
                    },
                )
                DropdownMenuItem(
                    text = { Text("큰 글씨 가사 보기") },
                    onClick = {
                        menuExpanded = false
                        onOpenLyrics()
                    },
                )
                DropdownMenuItem(
                    text = { Text("좋아요 해제") },
                    onClick = {
                        menuExpanded = false
                        onRemoveFavorite()
                    },
                )
            }
        }
    }
}
