package com.tsungmn.handadeulbible.ui.screens.recording

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.ui.components.ClipChip
import com.tsungmn.handadeulbible.ui.components.HandadeulTextField
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import org.jetbrains.compose.resources.painterResource

/**
 * 예배 종류 가로 슬라이드 행 + 사용자 직접 추가(`+ 추가`) 다이얼로그
 * - 기본값: 주일예배, 구역예배
 * - 필요 시 수요예배, 청년예배, 금요철야 등을 직접 추가해 영구 보관
 */
@Composable
fun WorshipTypeHorizontalRow(
    types: List<WorshipType>,
    selected: WorshipType?,
    includeAllOption: Boolean,
    onSelect: (WorshipType?) -> Unit,
    onAddCustomType: (String) -> WorshipType?,
    contentPadding: PaddingValues = PaddingValues(),
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var showAddDialog by remember { mutableStateOf(false) }
    var newTypeInput by remember { mutableStateOf("") }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (includeAllOption) {
            item(key = "worship_all") {
                ClipChip(
                    text = "전체",
                    selected = selected == null,
                    onClick = { onSelect(null) },
                )
            }
        }
        items(types, key = { it.code }) { type ->
            ClipChip(
                text = type.label,
                selected = selected?.code == type.code,
                onClick = { onSelect(type) },
            )
        }
        item(key = "worship_add") {
            Surface(
                onClick = {
                    newTypeInput = ""
                    showAddDialog = true
                },
                shape = HandadeulRadii.Chip,
                color = extendedColors.surfaceSubtle,
                contentColor = colorScheme.primary,
                border = BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outline),
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
                modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.homeCompactPillHeight),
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
                        modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                        tint = colorScheme.primary,
                    )
                    Text(
                        text = "추가",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = colorScheme.surface,
            title = {
                Text(
                    text = "예배 종류 추가",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
            },
            text = {
                HandadeulTextField(
                    value = newTypeInput,
                    onValueChange = { newTypeInput = it },
                    placeholder = "예: 수요예배, 청년예배, 금요철야",
                    singleLine = true,
                    compact = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newTypeInput.trim().isNotEmpty(),
                    onClick = {
                        val added = onAddCustomType(newTypeInput)
                        if (added != null) {
                            onSelect(added)
                        }
                        showAddDialog = false
                    },
                ) {
                    Text(
                        text = "추가",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (newTypeInput.trim().isNotEmpty()) {
                            colorScheme.primary
                        } else {
                            extendedColors.textInactive
                        },
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(
                        text = "취소",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.textMuted,
                    )
                }
            },
        )
    }
}

/**
 * 실시간 녹음 & 설교 상세 공용 타임스탬프 메모 입력 바
 * - 밑줄 없는 부드러운 채움(surfaceSubtle) + 고정 높이로 입력 전/후 높이 흔들림 없음
 */
@Composable
fun TimestampMemoComposer(
    timestampText: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    actionLabel: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.timestampComposerMinHeight),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = extendedColors.surfaceSubtle,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = HandadeulSpacing.sm,
                    end = HandadeulSpacing.xs,
                    top = HandadeulSpacing.xxs,
                    bottom = HandadeulSpacing.xxs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
        ) {
            Surface(
                shape = HandadeulRadii.Chip,
                color = colorScheme.primaryContainer,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Text(
                    text = timestampText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(
                        horizontal = HandadeulSpacing.xs,
                        vertical = HandadeulSpacing.xxs,
                    ),
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Surface(
                onClick = onSubmit,
                shape = HandadeulRadii.Pill,
                color = colorScheme.primary,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onPrimary,
                    modifier = Modifier.padding(
                        horizontal = HandadeulSpacing.sm,
                        vertical = HandadeulSpacing.xs,
                    ),
                )
            }
        }
    }
}
