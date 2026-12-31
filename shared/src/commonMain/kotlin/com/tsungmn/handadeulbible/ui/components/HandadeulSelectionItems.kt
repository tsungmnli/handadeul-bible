package com.tsungmn.handadeulbible.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_check
import handadeul_bible.shared.generated.resources.ic_delete_forever
import handadeul_bible.shared.generated.resources.ic_download
import handadeul_bible.shared.generated.resources.ic_radio_button_checked
import handadeul_bible.shared.generated.resources.ic_radio_button_unchecked
import org.jetbrains.compose.resources.painterResource

/**
 * 가로 긴 라디오 항목 (Figma: 가로 긴 라디오)
 * - 터치 영역 개선: Figma 44dp → 최소 48dp 확보
 */
@Composable
fun LongRadioItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    val containerColor = if (selected) colorScheme.surface else extendedColors.surfaceSubtle
    val contentColor = when {
        !enabled -> extendedColors.textInactive
        selected -> colorScheme.onSurface
        else -> extendedColors.textInactive
    }
    val iconColor = when {
        !enabled -> extendedColors.textInactive
        selected -> colorScheme.primary
        else -> extendedColors.textInactive
    }
    val border = if (selected) {
        BorderStroke(HandadeulBorders.selectedWidth, colorScheme.primary)
    } else {
        BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = containerColor,
        contentColor = contentColor,
        border = border,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = HandadeulSpacing.md,
                    vertical = HandadeulSpacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            Icon(
                painter = painterResource(
                    if (selected) Res.drawable.ic_radio_button_checked
                    else Res.drawable.ic_radio_button_unchecked,
                ),
                contentDescription = null,
                modifier = Modifier.size(HandadeulSizes.iconDefault),
                tint = iconColor,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                ),
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * 가로 긴 체크박스 항목 (Figma: 가로 긴 체크박스)
 */
@Composable
fun LongCheckboxItem(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    val containerColor = if (checked) colorScheme.surface else extendedColors.uncheckedRowSurface
    val contentColor = if (checked && enabled) colorScheme.onSurface else extendedColors.textInactive
    val iconColor = if (checked && enabled) colorScheme.primary else extendedColors.textInactive
    val border = if (checked) {
        BorderStroke(HandadeulBorders.defaultWidth, colorScheme.primary)
    } else {
        null
    }

    Surface(
        onClick = { onCheckedChange(!checked) },
        enabled = enabled,
        shape = RoundedCornerShape(HandadeulRadii.lg),
        color = containerColor,
        contentColor = contentColor,
        border = border,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.longCheckboxMinHeight)
            .semantics {
                this.selected = checked
                this.role = Role.Checkbox
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(HandadeulSizes.iconDefault),
                tint = iconColor,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal,
                ),
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * UI/음성 언어 선택 버튼 (Figma: 언어 선택 버튼)
 * - N개 언어(한국어, Монгол хэл, English, 中文 등)를 안전하게 수용하는 유동 높이
 */
@Composable
fun LanguageOptionButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    val containerColor = if (selected) extendedColors.selectedSurface else colorScheme.surface
    val border = if (selected) {
        BorderStroke(HandadeulBorders.selectedWidth, colorScheme.primary)
    } else {
        BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = HandadeulRadii.MdPlus,
        color = containerColor,
        contentColor = colorScheme.onSurface,
        border = border,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
            .semantics { this.selected = selected },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = HandadeulSpacing.md,
                    vertical = HandadeulSpacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = if (enabled) colorScheme.onSurface else extendedColors.textInactive,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (selected) {
                Spacer(modifier = Modifier.width(HandadeulSpacing.sm))
                Icon(
                    painter = painterResource(Res.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                    tint = colorScheme.primary,
                )
            }
        }
    }
}

/**
 * 병렬 성경 역본 선택 순서 (1차 / 2차 / 미선택)
 */
enum class BibleTranslationOrder {
    None,
    Primary,
    Secondary,
}

/**
 * 성경 역본 선택 버튼 (Figma: 성경 언어 선택 버튼)
 * - 개선 사항: Figma는 첫번째/두번째 배지가 좌/우로 갈려 선택 시 텍스트가 흔들렸지만,
 *   항상 좌측 정렬 텍스트 + 우측 번호 배지("1" / "2")로 고정해 가독성과 인지 안정성을 높였습니다.
 */
@Composable
fun BibleTranslationOptionButton(
    name: String,
    order: BibleTranslationOrder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    languageLabel: String? = null,
    enabled: Boolean = true,
    isDownloadAction: Boolean = false,
    isDownloading: Boolean = false,
    onDeleteClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val isSelected = order != BibleTranslationOrder.None

    val containerColor = if (isSelected) extendedColors.selectedSurface else colorScheme.surface
    val border = if (isSelected) {
        BorderStroke(HandadeulBorders.selectedWidth, colorScheme.primary)
    } else {
        BorderStroke(HandadeulBorders.defaultWidth, colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        enabled = enabled && !isDownloading,
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = containerColor,
        contentColor = colorScheme.onSurface,
        border = border,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
            .semantics { this.selected = isSelected },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = HandadeulSpacing.md,
                    end = if (onDeleteClick != null) HandadeulSpacing.xs else HandadeulSpacing.md,
                    top = HandadeulSpacing.sm,
                    bottom = HandadeulSpacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xxs),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    ),
                    color = if (enabled) colorScheme.onSurface else extendedColors.textInactive,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (languageLabel != null) {
                    Text(
                        text = languageLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isDownloading) colorScheme.primary else extendedColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isDownloading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                    strokeWidth = HandadeulBorders.selectedWidth,
                    color = colorScheme.primary,
                )
            } else if (isDownloadAction) {
                Icon(
                    painter = painterResource(Res.drawable.ic_download),
                    contentDescription = "$name 다운로드",
                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                    tint = colorScheme.primary,
                )
            } else {
                if (isSelected) {
                    val badgeNumber = if (order == BibleTranslationOrder.Primary) "1" else "2"
                    Box(
                        modifier = Modifier
                            .size(HandadeulSizes.selectionBadgeSize)
                            .clip(CircleShape)
                            .background(colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = badgeNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onPrimary,
                        )
                    }
                }
                if (onDeleteClick != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_delete_forever),
                            contentDescription = "$name 삭제",
                            modifier = Modifier.size(HandadeulSizes.iconInline),
                            tint = extendedColors.textMuted,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulSelectionItemsLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                LongRadioItem(text = "전체 성경 통독", selected = true, onClick = {})
                LongRadioItem(text = "신약 90일 집중 통독", selected = false, onClick = {})
                LongCheckboxItem(text = "원하는 시간에 통독 알림 받기", checked = true, onCheckedChange = {})
                LongCheckboxItem(text = "주일 예배 시작 알림", checked = false, onCheckedChange = {})
                LanguageOptionButton(title = "Монгол хэл", subtitle = "몽골어", selected = true, onClick = {})
                BibleTranslationOptionButton(
                    name = "개역개정",
                    languageLabel = "한국어",
                    order = BibleTranslationOrder.Primary,
                    onClick = {},
                )
                BibleTranslationOptionButton(
                    name = "Ариун Библи",
                    languageLabel = "Монгол хэл",
                    order = BibleTranslationOrder.Secondary,
                    onClick = {},
                )
                BibleTranslationOptionButton(
                    name = "ESV",
                    languageLabel = "English",
                    order = BibleTranslationOrder.None,
                    onClick = {},
                )
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulSelectionItemsDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                LongRadioItem(text = "전체 성경 통독", selected = true, onClick = {})
                LongCheckboxItem(text = "원하는 시간에 통독 알림 받기", checked = false, onCheckedChange = {})
                LanguageOptionButton(title = "English", subtitle = "영어", selected = true, onClick = {})
                BibleTranslationOptionButton(
                    name = "和合本 (简体中文)",
                    languageLabel = "중국어 간체",
                    order = BibleTranslationOrder.Secondary,
                    onClick = {},
                )
            }
        }
    }
}
