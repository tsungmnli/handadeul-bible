package com.tsungmn.handadeulbible.ui.screens.recording

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.tsungmn.handadeulbible.domain.model.WorshipType
import com.tsungmn.handadeulbible.ui.components.ClipChip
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
import handadeul_bible.shared.generated.resources.ic_delete_forever
import org.jetbrains.compose.resources.painterResource

/**
 * 예배 종류 가로 슬라이드 행 + 모달 없는 인라인 직접 추가(`+ 추가`) 입력 바
 * - 기본값: 주일예배, 구역예배
 * - 필요 시 수요예배, 청년예배, 금요철야 등을 중첩 모달 없이 바로 펼쳐 추가
 */
@Composable
fun WorshipTypeHorizontalRow(
    types: List<WorshipType>,
    selected: WorshipType?,
    includeAllOption: Boolean,
    onSelect: (WorshipType?) -> Unit,
    onAddCustomType: (String) -> WorshipType?,
    onRemoveCustomType: ((WorshipType) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(),
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val layoutDirection = LocalLayoutDirection.current
    var isAdding by remember { mutableStateOf(false) }
    var newTypeInput by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    val horizontalStart = contentPadding.calculateStartPadding(layoutDirection)
    val horizontalEnd = contentPadding.calculateEndPadding(layoutDirection)

    fun submitNewType() {
        if (newTypeInput.trim().isEmpty()) return
        val added = onAddCustomType(newTypeInput)
        if (added != null) {
            onSelect(added)
        }
        newTypeInput = ""
        isAdding = false
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (includeAllOption) {
                item(key = "worship_all", contentType = "worship_filter_chip") {
                    ClipChip(
                        text = "전체",
                        selected = selected == null,
                        onClick = { onSelect(null) },
                    )
                }
            }
            items(
                items = types,
                key = { it.code },
                contentType = { type -> if (type.isDefault) "worship_default_chip" else "worship_custom_chip" },
            ) { type ->
                val isSelected = selected?.code == type.code
                if (type.isDefault || onRemoveCustomType == null) {
                    ClipChip(
                        text = type.label,
                        selected = isSelected,
                        onClick = { onSelect(type) },
                    )
                } else {
                    CustomWorshipTypeChip(
                        type = type,
                        isSelected = isSelected,
                        includeAllOption = includeAllOption,
                        onSelect = onSelect,
                        onRemove = { removed ->
                            onRemoveCustomType(removed)
                            if (isSelected) {
                                onSelect(if (includeAllOption) null else WorshipType.SUNDAY)
                            }
                        },
                    )
                }
            }
            item(key = "worship_add", contentType = "worship_add_chip") {
                Surface(
                    onClick = {
                        if (isAdding) {
                            isAdding = false
                            newTypeInput = ""
                        } else {
                            newTypeInput = ""
                            isAdding = true
                        }
                    },
                    shape = HandadeulRadii.Chip,
                    color = if (isAdding) colorScheme.primaryContainer else extendedColors.surfaceSubtle,
                    contentColor = if (isAdding) colorScheme.onPrimaryContainer else colorScheme.primary,
                    border = if (isAdding) null else {
                        BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outline)
                    },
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
                            painter = painterResource(
                                if (isAdding) Res.drawable.ic_close else Res.drawable.ic_add,
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(HandadeulSizes.tabCloseIconSize),
                            tint = if (isAdding) colorScheme.onPrimaryContainer else colorScheme.primary,
                        )
                        Text(
                            text = if (isAdding) "닫기" else "추가",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isAdding) colorScheme.onPrimaryContainer else colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isAdding,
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
            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }
            val canSubmit = newTypeInput.trim().isNotEmpty()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = horizontalStart, end = horizontalEnd)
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
                    Box(modifier = Modifier.weight(1f)) {
                        if (newTypeInput.isEmpty()) {
                            Text(
                                text = "예: 수요예배, 청년예배, 금요철야",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extendedColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = newTypeInput,
                            onValueChange = { newTypeInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitNewType() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    Surface(
                        onClick = ::submitNewType,
                        enabled = canSubmit,
                        shape = HandadeulRadii.Pill,
                        color = if (canSubmit) colorScheme.primary else extendedColors.disabledPrimaryContainer,
                        contentColor = if (canSubmit) colorScheme.onPrimary else extendedColors.disabledPrimaryContent,
                        tonalElevation = HandadeulElevation.flat,
                        shadowElevation = HandadeulElevation.flat,
                    ) {
                        Text(
                            text = "추가",
                            style = MaterialTheme.typography.labelSmall,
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
}

/**
 * 사용자 추가 예배 종류 칩 (기본 `ClipChip` 외형 1:1 + 재탭/롱프레스 앵커형 삭제 DropdownMenu)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomWorshipTypeChip(
    type: WorshipType,
    isSelected: Boolean,
    includeAllOption: Boolean,
    onSelect: (WorshipType?) -> Unit,
    onRemove: (WorshipType) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) colorScheme.primary else colorScheme.surface,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "customWorshipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "customWorshipContent",
    )
    val border = if (!isSelected) {
        BorderStroke(
            width = HandadeulBorders.defaultWidth,
            color = colorScheme.outlineVariant,
        )
    } else {
        null
    }

    Box {
        Surface(
            shape = HandadeulRadii.Chip,
            color = containerColor,
            contentColor = contentColor,
            border = border,
            tonalElevation = HandadeulElevation.flat,
            shadowElevation = HandadeulElevation.flat,
            modifier = Modifier
                .wrapContentWidth()
                .defaultMinSize(minHeight = HandadeulSizes.homeCompactPillHeight)
                .semantics {
                    this.selected = isSelected
                    this.role = Role.Checkbox
                },
        ) {
            Box(
                modifier = Modifier
                    .clip(HandadeulRadii.Chip)
                    .combinedClickable(
                        onClick = {
                            if (isSelected) menuExpanded = true else onSelect(type)
                        },
                        onLongClick = { menuExpanded = true },
                    )
                    .padding(
                        horizontal = HandadeulSpacing.md,
                        vertical = HandadeulSpacing.xs,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = type.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            modifier = Modifier.background(colorScheme.surface),
        ) {
            if (includeAllOption && isSelected) {
                DropdownMenuItem(
                    text = { Text("필터 해제") },
                    onClick = {
                        menuExpanded = false
                        onSelect(null)
                    },
                )
                HorizontalDivider(
                    thickness = HandadeulBorders.defaultWidth,
                    color = extendedColors.divider,
                )
            } else if (!isSelected) {
                DropdownMenuItem(
                    text = { Text("선택") },
                    onClick = {
                        menuExpanded = false
                        onSelect(type)
                    },
                )
                HorizontalDivider(
                    thickness = HandadeulBorders.defaultWidth,
                    color = extendedColors.divider,
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = "\"${type.label}\" 삭제",
                        color = colorScheme.error,
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.ic_delete_forever),
                        contentDescription = null,
                        modifier = Modifier.size(HandadeulSizes.iconInline),
                        tint = colorScheme.error,
                    )
                },
                onClick = {
                    menuExpanded = false
                    onRemove(type)
                },
            )
        }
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
