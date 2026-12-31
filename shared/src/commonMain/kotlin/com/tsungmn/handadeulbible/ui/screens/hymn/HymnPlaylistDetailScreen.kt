package com.tsungmn.handadeulbible.ui.screens.hymn

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.HandadeulTopBar
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_check
import handadeul_bible.shared.generated.resources.ic_more_vert
import handadeul_bible.shared.generated.resources.ic_music_note
import handadeul_bible.shared.generated.resources.ic_pause
import handadeul_bible.shared.generated.resources.ic_play_arrow
import handadeul_bible.shared.generated.resources.ic_replay_10
import handadeul_bible.shared.generated.resources.ic_swap_horiz
import org.jetbrains.compose.resources.painterResource

/**
 * Phase 6.2 사용자 플레이리스트 상세 화면 (Depth-1)
 */
@Composable
fun HymnPlaylistDetailScreen(
    playlistId: String,
    uiState: HymnUiState,
    isDarkTheme: Boolean,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPlayAll: (List<HymnItem>, Boolean) -> Unit,
    onTogglePlayPause: () -> Unit = {},
    onSelectHymn: (String, Boolean) -> Unit,
    onOpenSheetViewer: (String) -> Unit,
    onOpenLyrics: (String) -> Unit,
    onToggleHymnInPlaylist: (String, String) -> Boolean,
    onRemoveHymn: (String, String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onNavigateBack: () -> Unit,
    miniPlayerContent: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val playlist = uiState.playlists.firstOrNull { it.id == playlistId }
    val hymns = remember(uiState.allHymns, uiState.playlists, playlistId) {
        uiState.hymnsInPlaylist(playlistId)
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var isRenaming by remember { mutableStateOf(false) }
    var renameDraft by remember(playlist?.name) { mutableStateOf(playlist?.name.orEmpty()) }
    var isAddingHymns by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }

    val filteredCatalog = remember(uiState.allHymns, pickerQuery) {
        HymnSearchMatcher.filter(uiState.allHymns, pickerQuery, null)
    }

    PlatformBackHandler(enabled = true) {
        if (isAddingHymns) {
            isAddingHymns = false
        } else {
            onNavigateBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .navigationBarsPadding(),
    ) {
        HandadeulTopBar(
            title = if (isAddingHymns) "찬송가 담기" else (playlist?.name ?: "플레이리스트"),
            onNavigateBack = {
                if (isAddingHymns) {
                    isAddingHymns = false
                } else {
                    onNavigateBack()
                }
            },
            actions = {
                if (isAddingHymns && playlist != null) {
                    ClipChip(
                        text = "완료 (${playlist.hymnIds.size})",
                        selected = true,
                        onClick = { isAddingHymns = false },
                        modifier = Modifier.padding(end = HandadeulSpacing.xs),
                    )
                } else if (playlist != null) {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_more_vert),
                                contentDescription = "플레이리스트 메뉴",
                                tint = colorScheme.onBackground,
                                modifier = Modifier.size(HandadeulSizes.iconDefault),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("곡 추가") },
                                onClick = {
                                    menuExpanded = false
                                    pickerQuery = ""
                                    isAddingHymns = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("이름 바꾸기") },
                                onClick = {
                                    menuExpanded = false
                                    renameDraft = playlist.name
                                    isRenaming = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("플레이리스트 삭제") },
                                onClick = {
                                    menuExpanded = false
                                    onDeletePlaylist(playlist.id)
                                    onNavigateBack()
                                },
                            )
                        }
                    }
                }
            },
        )

        if (isAddingHymns && playlist != null) {
            AdaptiveContentContainer(
                maxWidth = HandadeulSizes.readableMaxWidth,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding(),
            ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HandadeulTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    placeholder = "번호·제목·초성 검색 (예: 122, ㄱㅃ)",
                    compact = true,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = HandadeulSpacing.screenHorizontal,
                            vertical = HandadeulSpacing.sm,
                        ),
                )
                if (filteredCatalog.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = HandadeulSpacing.screenHorizontal),
                        contentAlignment = Alignment.Center,
                    ) {
                        HandadeulEmptyState(
                            iconRes = Res.drawable.ic_music_note,
                            title = "검색 결과가 없어요",
                            description = "번호나 제목, 초성으로 다시 검색해보세요.",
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
                            items = filteredCatalog,
                            key = { it.id },
                            contentType = { "catalog_hymn_picker_row" },
                        ) { hymn ->
                            val isSelected = hymn.id in playlist.hymnIds
                            Surface(
                                onClick = { onToggleHymnInPlaylist(playlist.id, hymn.id) },
                                shape = RoundedCornerShape(HandadeulRadii.md),
                                color = if (isSelected) {
                                    colorScheme.primaryContainer
                                } else {
                                    colorScheme.surface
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
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = HandadeulSpacing.sm,
                                            end = HandadeulSpacing.lg,
                                            top = HandadeulSpacing.xs,
                                            bottom = HandadeulSpacing.xs,
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                                ) {
                                    HymnMiniThumbnail(
                                        hymn = hymn,
                                        isDarkTheme = isDarkTheme,
                                        darkSheetStyle = uiState.darkSheetStyle,
                                        size = HandadeulSizes.hymnListThumbSize,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hymn.formattedNumber,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = if (isSelected) {
                                                colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                            } else {
                                                extendedColors.textMuted
                                            },
                                        )
                                        Text(
                                            text = hymn.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            color = if (isSelected) {
                                                colorScheme.onPrimaryContainer
                                            } else {
                                                colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        painter = painterResource(
                                            if (isSelected) Res.drawable.ic_check else Res.drawable.ic_add,
                                        ),
                                        contentDescription = if (isSelected) "담김" else "담기",
                                        tint = if (isSelected) colorScheme.primary else extendedColors.textMuted,
                                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
            return@Column
        }

        AdaptiveContentContainer(
            maxWidth = HandadeulSizes.readableMaxWidth,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalSafeDrawingPadding(),
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = isRenaming && playlist != null) {
            val submitRename = {
                if (playlist != null && renameDraft.isNotBlank()) {
                    onRenamePlaylist(playlist.id, renameDraft)
                    isRenaming = false
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalSafeDrawingPadding()
                    .padding(
                        horizontal = HandadeulSpacing.screenHorizontal,
                        vertical = HandadeulSpacing.xs,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                HandadeulTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    placeholder = "새 이름",
                    compact = true,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitRename() }),
                    modifier = Modifier.weight(1f),
                )
                HandadeulButton(
                    text = "저장",
                    onClick = submitRename,
                    enabled = renameDraft.isNotBlank(),
                    variant = HandadeulButtonVariant.Confirm,
                    compactShape = true,
                    fillWidth = false,
                )
            }
        }

        // 곡 수 + 곡 추가 · 반복 · 셔플 · 전체 재생
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalSafeDrawingPadding()
                .padding(
                    horizontal = HandadeulSpacing.screenHorizontal,
                    vertical = HandadeulSpacing.md,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                Text(
                    text = "곡 ${hymns.size}개",
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textMuted,
                    maxLines = 1,
                )
                if (playlist != null) {
                    ClipChip(
                        text = "+ 곡 추가",
                        selected = false,
                        onClick = {
                            pickerQuery = ""
                            isAddingHymns = true
                        },
                    )
                }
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
            val isPlaylistPlaying = uiState.isPlaying &&
                uiState.currentHymnId != null &&
                hymns.any { it.id == uiState.currentHymnId }
            Surface(
                onClick = {
                    if (isPlaylistPlaying) {
                        onTogglePlayPause()
                    } else {
                        onPlayAll(hymns, uiState.isShuffleEnabled)
                    }
                },
                enabled = hymns.isNotEmpty(),
                shape = CircleShape,
                color = if (isPlaylistPlaying) colorScheme.primary else colorScheme.surface,
                border = if (isPlaylistPlaying) {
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
                            if (isPlaylistPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow,
                        ),
                        contentDescription = if (isPlaylistPlaying) "일시정지" else "전체 재생",
                        tint = if (isPlaylistPlaying) colorScheme.onPrimary else colorScheme.onSurface,
                        modifier = Modifier.size(HandadeulSizes.iconDefault),
                    )
                }
            }
        }

        if (hymns.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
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
                        title = "아직 담긴 찬송가가 없어요",
                        description = "아래 버튼으로 예배나 주제에 맞는 찬송가를 담아보세요.",
                    )
                    if (playlist != null) {
                        HandadeulButton(
                            text = "찬송가 담기",
                            onClick = {
                                pickerQuery = ""
                                isAddingHymns = true
                            },
                            variant = HandadeulButtonVariant.Confirm,
                            compactShape = true,
                            fillWidth = false,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    horizontal = HandadeulSpacing.screenHorizontal,
                    vertical = HandadeulSpacing.xs,
                ),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                items(
                    items = hymns,
                    key = { it.id },
                    contentType = { "playlist_hymn_row" },
                ) { hymn ->
                    var rowMenuExpanded by remember { mutableStateOf(false) }
                    val isCurrent = uiState.currentHymnId == hymn.id && uiState.hasActivePlaybackSession
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectHymn(hymn.id, true) }
                            .padding(vertical = HandadeulSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    ) {
                        HymnMiniThumbnail(
                            hymn = hymn,
                            isDarkTheme = isDarkTheme,
                            darkSheetStyle = uiState.darkSheetStyle,
                            size = HandadeulSizes.hymnListThumbSize,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isCurrent && uiState.isPlaying) {
                                    "${hymn.formattedNumber} · 재생 중"
                                } else {
                                    hymn.formattedNumber
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = if (isCurrent) colorScheme.primary else extendedColors.textMuted,
                            )
                            Text(
                                text = hymn.title,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isCurrent) colorScheme.primary else colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { rowMenuExpanded = true },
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
                                expanded = rowMenuExpanded,
                                onDismissRequest = { rowMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("재생") },
                                    onClick = {
                                        rowMenuExpanded = false
                                        onSelectHymn(hymn.id, true)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("악보 확대 보기") },
                                    onClick = {
                                        rowMenuExpanded = false
                                        onOpenSheetViewer(hymn.id)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("큰 글씨 가사 보기") },
                                    onClick = {
                                        rowMenuExpanded = false
                                        onOpenLyrics(hymn.id)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("플레이리스트에서 제거") },
                                    onClick = {
                                        rowMenuExpanded = false
                                        onRemoveHymn(playlistId, hymn.id)
                                    },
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
}
