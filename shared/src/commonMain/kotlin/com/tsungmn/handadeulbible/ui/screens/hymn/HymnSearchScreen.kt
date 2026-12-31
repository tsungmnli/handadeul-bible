package com.tsungmn.handadeulbible.ui.screens.hymn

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.tsungmn.handadeulbible.core.platform.PlatformBackHandler
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.ui.components.AdaptiveContentContainer
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulEmptyState
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.components.horizontalSafeDrawingPadding
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_arrow_back
import handadeul_bible.shared.generated.resources.ic_close
import handadeul_bible.shared.generated.resources.ic_kid_star
import handadeul_bible.shared.generated.resources.ic_kid_star_filled
import handadeul_bible.shared.generated.resources.ic_music_note
import org.jetbrains.compose.resources.painterResource

/**
 * Phase 6.2 찬양 검색 & 100단위 퀵점프 전체 페이지 (Depth-1)
 */
@Composable
fun HymnSearchScreen(
    uiState: HymnUiState,
    isDarkTheme: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectHundredRange: (Int?) -> Unit,
    onSelectHymn: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val showingRecent = uiState.searchQuery.isBlank() && uiState.selectedHundredRange == null
    val displayItems = if (showingRecent) uiState.recentHymns else uiState.filteredHymns
    val hundredRanges = listOf(null to "전체", 0 to "000~", 100 to "100~", 200 to "200~", 300 to "300~", 400 to "400~", 500 to "500~", 600 to "600~")

    PlatformBackHandler(enabled = true) { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(
                    start = HandadeulSpacing.xs,
                    end = HandadeulSpacing.screenHorizontal,
                    top = HandadeulSpacing.sm,
                    bottom = HandadeulSpacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_arrow_back),
                    contentDescription = "뒤로 가기",
                    tint = colorScheme.onBackground,
                    modifier = Modifier.size(HandadeulSizes.iconChrome),
                )
            }
            HandadeulTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                placeholder = "번호·제목·초성·가사 검색",
                compact = true,
                modifier = Modifier.weight(1f),
            )
            if (uiState.searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_close),
                        contentDescription = "검색어 지우기",
                        tint = extendedColors.textMuted,
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                    )
                }
            }
        }

        AdaptiveContentContainer(
            maxWidth = HandadeulSizes.readableMaxWidth,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalSafeDrawingPadding(),
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
        // 100단위 퀵점프 칩 (가로 스크롤)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = HandadeulSpacing.screenHorizontal,
                vertical = HandadeulSpacing.xs,
            ),
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            items(
                items = hundredRanges,
                key = { it.first ?: -1 },
                contentType = { "hundred_range_chip" },
            ) { (range, label) ->
                ClipChip(
                    text = label,
                    selected = uiState.selectedHundredRange == range,
                    onClick = { onSelectHundredRange(range) },
                )
            }
        }

        Text(
            text = if (showingRecent) "최근" else "검색 결과 ${displayItems.size}곡",
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onBackground,
            modifier = Modifier.padding(
                horizontal = HandadeulSpacing.screenHorizontal,
                vertical = HandadeulSpacing.sm,
            ),
        )

        if (displayItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = HandadeulSpacing.screenHorizontal),
                contentAlignment = Alignment.Center,
            ) {
                HandadeulEmptyState(
                    iconRes = Res.drawable.ic_music_note,
                    title = if (showingRecent) "최근 본 찬송가가 없어요" else "일치하는 찬송가가 없어요",
                    description = if (showingRecent) "위 검색창이나 100단위 버튼으로 찬송가를 찾아보세요." else "다른 번호, 초성, 제목으로 검색해 보세요.",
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
                    items = displayItems,
                    key = { it.id },
                    contentType = { "hymn_search_row" },
                ) { hymn ->
                    HymnSearchRow(
                        hymn = hymn,
                        isFavorite = hymn.id in uiState.favoriteIds,
                        showRemoveRecent = showingRecent,
                        isDarkTheme = isDarkTheme,
                        darkSheetStyle = uiState.darkSheetStyle,
                        onClick = { onSelectHymn(hymn.id) },
                        onToggleFavorite = { onToggleFavorite(hymn.id) },
                        onRemoveRecent = { onRemoveRecent(hymn.id) },
                    )
                }
            }
        }
        }
        }
    }
}

@Composable
private fun HymnSearchRow(
    hymn: HymnItem,
    isFavorite: Boolean,
    showRemoveRecent: Boolean,
    isDarkTheme: Boolean,
    darkSheetStyle: com.tsungmn.handadeulbible.domain.model.HymnSheetDarkStyle,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemoveRecent: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(HandadeulSizes.minTouchTarget),
        ) {
            Icon(
                painter = painterResource(if (isFavorite) Res.drawable.ic_kid_star_filled else Res.drawable.ic_add),
                contentDescription = if (isFavorite) "좋아요 해제" else "좋아요 추가",
                tint = if (isFavorite) colorScheme.primary else extendedColors.textMuted,
                modifier = Modifier.size(HandadeulSizes.iconDefault),
            )
        }
        if (showRemoveRecent) {
            IconButton(
                onClick = onRemoveRecent,
                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = "최근 기록 삭제",
                    tint = extendedColors.textMuted,
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                )
            }
        }
    }
}
