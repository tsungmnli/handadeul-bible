package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulMotion
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import com.tsungmn.handadeulbible.ui.theme.handadeulPressScale
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_bookmark
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * 한다들성경 필 칩 (Figma: 클립)
 * - 시각적 크기는 슬림하게 유지(5dp V / 15dp H, r=17dp)하되,
 *   외부 컨테이너로 최소 48dp 터치 높이를 확보해 예배 중 오터치를 방지합니다.
 * - 긴 몽골어·영어 라벨도 잘리지 않도록 wrapContentWidth 적용
 */
@Composable
fun ClipChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: DrawableResource? = null,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    val interactionSource = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> extendedColors.disabledNeutralContainer
            selected -> colorScheme.primary
            else -> colorScheme.surface
        },
        animationSpec = HandadeulMotion.colorSpec(),
        label = "clipChipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> extendedColors.textInactive
            selected -> colorScheme.onPrimary
            else -> colorScheme.onSurface
        },
        animationSpec = HandadeulMotion.colorSpec(),
        label = "clipChipContent",
    )
    val border = if (!selected && enabled) {
        BorderStroke(
            width = HandadeulBorders.defaultWidth,
            color = colorScheme.outlineVariant,
        )
    } else {
        null
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = HandadeulRadii.Chip,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        interactionSource = interactionSource,
        modifier = modifier
            .handadeulPressScale(
                interactionSource = interactionSource,
                enabled = enabled,
            )
            .wrapContentWidth()
            .semantics {
                this.selected = selected
                this.role = Role.Checkbox
            },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = HandadeulSpacing.md,
                vertical = HandadeulSpacing.xs,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    modifier = Modifier.size(HandadeulSizes.iconInline),
                    tint = contentColor,
                )
                Spacer(modifier = Modifier.width(HandadeulSpacing.xs))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Preview
@Composable
private fun ClipChipLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            FlowRow(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                ClipChip(text = "한국어", selected = true, onClick = {})
                ClipChip(text = "Монгол хэл", selected = false, onClick = {})
                ClipChip(text = "English", selected = false, onClick = {})
                ClipChip(text = "북마크", selected = true, leadingIcon = Res.drawable.ic_bookmark, onClick = {})
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Preview
@Composable
private fun ClipChipDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            FlowRow(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            ) {
                ClipChip(text = "한국어", selected = false, onClick = {})
                ClipChip(text = "Монгол хэл", selected = true, onClick = {})
                ClipChip(text = "简体中文", selected = false, onClick = {})
            }
        }
    }
}
