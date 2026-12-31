package com.tsungmn.handadeulbible.ui.screens.hymn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.tsungmn.handadeulbible.domain.model.HymnItem
import com.tsungmn.handadeulbible.domain.model.HymnPlaylist
import com.tsungmn.handadeulbible.ui.components.HandadeulBottomSheet
import com.tsungmn.handadeulbible.ui.components.HandadeulButton
import com.tsungmn.handadeulbible.ui.components.HandadeulButtonVariant
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_check
import org.jetbrains.compose.resources.painterResource

/**
 * 공용 "새 플레이리스트 만들기" 바텀시트
 * - 단일 입력행 + 만들기 버튼으로 단순화 (장식용 프리셋·현재 곡 자동 첨부 토글 배제)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePlaylistBottomSheet(
    onDismissRequest: () -> Unit,
    onCreate: (String) -> Unit,
) {
    val extendedColors = HandadeulTheme.colors
    var name by remember { mutableStateOf("") }

    val submit = {
        val cleanName = name.trim()
        if (cleanName.isNotEmpty()) {
            onCreate(cleanName)
            name = ""
        }
    }

    HandadeulBottomSheet(
        onDismissRequest = onDismissRequest,
        isFormSheet = true,
        title = "새 플레이리스트 만들기",
    ) {
        Text(
            text = "예배 순서나 주제별로 찬송가를 모아보세요.",
            style = MaterialTheme.typography.bodyMedium,
            color = extendedColors.textMuted,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            HandadeulTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = "예: 주일예배, 구역예배",
                compact = true,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f),
            )
            HandadeulButton(
                text = "만들기",
                onClick = submit,
                enabled = name.isNotBlank(),
                variant = HandadeulButtonVariant.Confirm,
                compactShape = true,
                fillWidth = false,
            )
        }
    }
}

/**
 * 현재 곡 전용 "플레이리스트에 담기" 바텀시트
 * - 새 플레이리스트 생성 시 현재 곡 즉시 포함
 * - 기존 플레이리스트 원탭 담기/빼기 토글
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistBottomSheet(
    hymn: HymnItem,
    playlists: List<HymnPlaylist>,
    onDismissRequest: () -> Unit,
    onCreateAndAdd: (String) -> Unit,
    onTogglePlaylist: (HymnPlaylist) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var newName by remember { mutableStateOf("") }

    val submit = {
        val cleanName = newName.trim()
        if (cleanName.isNotEmpty()) {
            onCreateAndAdd(cleanName)
            newName = ""
        }
    }

    HandadeulBottomSheet(
        onDismissRequest = onDismissRequest,
        isFormSheet = true,
        title = "플레이리스트에 담기",
    ) {
        Text(
            text = "${hymn.formattedNumber} ${hymn.title}",
            style = MaterialTheme.typography.bodyMedium,
            color = extendedColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            HandadeulTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = "예: 주일예배, 구역예배",
                compact = true,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f),
            )
            HandadeulButton(
                text = "만들기",
                onClick = submit,
                enabled = newName.isNotBlank(),
                variant = HandadeulButtonVariant.Confirm,
                compactShape = true,
                fillWidth = false,
            )
        }

        if (playlists.isNotEmpty()) {
            HorizontalDivider(
                thickness = HandadeulBorders.defaultWidth,
                color = extendedColors.divider,
            )
            Column(verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs)) {
                playlists.forEach { playlist ->
                    val isInPlaylist = hymn.id in playlist.hymnIds
                    Surface(
                        onClick = { onTogglePlaylist(playlist) },
                        shape = RoundedCornerShape(HandadeulRadii.md),
                        color = if (isInPlaylist) {
                            colorScheme.primaryContainer
                        } else {
                            colorScheme.surface
                        },
                        border = BorderStroke(
                            width = HandadeulBorders.defaultWidth,
                            color = if (isInPlaylist) {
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
                                    start = HandadeulSpacing.md,
                                    end = HandadeulSpacing.lg,
                                    top = HandadeulSpacing.sm,
                                    bottom = HandadeulSpacing.sm,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.md),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = if (isInPlaylist) {
                                        colorScheme.onPrimaryContainer
                                    } else {
                                        colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "곡 ${playlist.hymnIds.size}개",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                    color = if (isInPlaylist) {
                                        colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    } else {
                                        extendedColors.textMuted
                                    },
                                )
                            }
                            Icon(
                                painter = painterResource(
                                    if (isInPlaylist) Res.drawable.ic_check else Res.drawable.ic_add,
                                ),
                                contentDescription = if (isInPlaylist) "담김" else "담기",
                                tint = if (isInPlaylist) {
                                    colorScheme.primary
                                } else {
                                    extendedColors.textMuted
                                },
                                modifier = Modifier.size(HandadeulSizes.iconDefault),
                            )
                        }
                    }
                }
            }
        }
    }
}
