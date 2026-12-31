package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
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
import handadeul_bible.shared.generated.resources.ic_check
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * 한다들성경 공통 버튼 변형 (Figma: 버튼)
 * - Destructive: 녹음 삭제/취소 등 되돌릴 수 없는 작업 확인 전용
 */
enum class HandadeulButtonVariant {
    Confirm,
    Disabled,
    Default,
    Cancel,
    Selected,
    Destructive,
}

@Composable
fun HandadeulButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: HandadeulButtonVariant = HandadeulButtonVariant.Confirm,
    enabled: Boolean = variant != HandadeulButtonVariant.Disabled,
    isLoading: Boolean = false,
    compactShape: Boolean = false,
    leadingIcon: DrawableResource? = null,
    fillWidth: Boolean = true,
) {
    val extendedColors = HandadeulTheme.colors
    val colorScheme = MaterialTheme.colorScheme
    val effectiveVariant = if (enabled) variant else HandadeulButtonVariant.Disabled
    val isInteractive = enabled && !isLoading

    val interactionSource = remember { MutableInteractionSource() }

    val targetContainerColor = when (effectiveVariant) {
        HandadeulButtonVariant.Confirm -> colorScheme.primary
        HandadeulButtonVariant.Disabled -> extendedColors.disabledPrimaryContainer
        HandadeulButtonVariant.Default -> colorScheme.surface
        HandadeulButtonVariant.Cancel -> extendedColors.disabledNeutralContainer
        HandadeulButtonVariant.Selected -> extendedColors.selectedButtonSurface
        HandadeulButtonVariant.Destructive -> extendedColors.recordingAccent
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "handadeulButtonContainer",
    )

    val targetContentColor = when (effectiveVariant) {
        HandadeulButtonVariant.Confirm -> colorScheme.onPrimary
        HandadeulButtonVariant.Disabled -> extendedColors.disabledPrimaryContent
        HandadeulButtonVariant.Default -> colorScheme.onSurface
        HandadeulButtonVariant.Cancel -> colorScheme.onSurface
        HandadeulButtonVariant.Selected -> colorScheme.onSurface
        HandadeulButtonVariant.Destructive -> colorScheme.onError
    }
    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = HandadeulMotion.colorSpec(),
        label = "handadeulButtonContent",
    )

    val border = when (effectiveVariant) {
        HandadeulButtonVariant.Selected -> BorderStroke(
            width = HandadeulBorders.selectedWidth,
            color = extendedColors.selectedButtonBorder,
        )
        HandadeulButtonVariant.Default -> BorderStroke(
            width = HandadeulBorders.defaultWidth,
            color = colorScheme.outlineVariant,
        )
        else -> null
    }

    val shape = if (compactShape) {
        HandadeulRadii.MdPlus
    } else {
        RoundedCornerShape(HandadeulRadii.lg)
    }

    Surface(
        onClick = onClick,
        enabled = isInteractive,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
        interactionSource = interactionSource,
        modifier = modifier
            .handadeulPressScale(
                interactionSource = interactionSource,
                enabled = isInteractive,
            )
            .defaultMinSize(minHeight = HandadeulSizes.buttonHeight)
            .semantics { role = Role.Button },
    ) {
        Row(
            modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .padding(
                    PaddingValues(
                        horizontal = if (fillWidth) HandadeulSpacing.md else HandadeulSpacing.lg,
                        vertical = if (fillWidth) HandadeulSpacing.md else HandadeulSpacing.sm,
                    ),
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(HandadeulSizes.spinnerSize),
                    color = contentColor,
                    strokeWidth = HandadeulSizes.spinnerStroke,
                )
                Spacer(modifier = Modifier.width(HandadeulSpacing.sm))
            } else if (leadingIcon != null) {
                Icon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    modifier = Modifier.size(HandadeulSizes.iconDefault),
                    tint = contentColor,
                )
                Spacer(modifier = Modifier.width(HandadeulSpacing.sm))
            }

            Text(
                text = text,
                style = if (fillWidth) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = if (fillWidth) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun HandadeulButtonLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                HandadeulButton(text = "확인", onClick = {}, variant = HandadeulButtonVariant.Confirm)
                HandadeulButton(text = "선택됨", onClick = {}, variant = HandadeulButtonVariant.Selected, leadingIcon = Res.drawable.ic_check)
                HandadeulButton(text = "기본 버튼", onClick = {}, variant = HandadeulButtonVariant.Default)
                HandadeulButton(text = "취소", onClick = {}, variant = HandadeulButtonVariant.Cancel)
                HandadeulButton(text = "비활성화", onClick = {}, variant = HandadeulButtonVariant.Disabled)
                HandadeulButton(text = "녹음 삭제", onClick = {}, variant = HandadeulButtonVariant.Destructive)
                HandadeulButton(text = "저장 중", onClick = {}, isLoading = true)
                HandadeulButton(text = "Монгол хэлээр үргэлжлүүлэх", onClick = {})
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulButtonDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                HandadeulButton(text = "확인", onClick = {}, variant = HandadeulButtonVariant.Confirm)
                HandadeulButton(text = "선택됨", onClick = {}, variant = HandadeulButtonVariant.Selected)
                HandadeulButton(text = "기본 버튼", onClick = {}, variant = HandadeulButtonVariant.Default)
                HandadeulButton(text = "취소", onClick = {}, variant = HandadeulButtonVariant.Cancel)
                HandadeulButton(text = "비활성화", onClick = {}, variant = HandadeulButtonVariant.Disabled)
                HandadeulButton(text = "녹음 삭제", onClick = {}, variant = HandadeulButtonVariant.Destructive)
            }
        }
    }
}
