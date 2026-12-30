package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_close
import org.jetbrains.compose.resources.painterResource

/**
 * 한다들성경 밑줄형 텍스트 입력창 (Figma: 텍스트 입력)
 * - WCAG AA 대비 개선: 플레이스홀더에 extended.textMuted 사용
 * - 입력값이 있을 때 원탭 지우기(48dp 터치 타깃) 제공
 */
@Composable
fun HandadeulTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    showClearButton: Boolean = true,
    compact: Boolean = false,
    clearContentDescription: String = "입력 내용 지우기",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var isFocused by remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val inputTextStyle = if (compact) {
        MaterialTheme.typography.bodyLarge
    } else {
        MaterialTheme.typography.headlineMedium
    }
    val rowMinHeight = if (compact) {
        HandadeulSizes.timestampComposerMinHeight
    } else {
        HandadeulSizes.minTouchTarget
    }

    val underlineColor by animateColorAsState(
        targetValue = when {
            isError -> colorScheme.error
            isFocused -> colorScheme.primary
            else -> colorScheme.outline
        },
        label = "textFieldUnderlineColor",
    )
    val underlineThickness = if (isFocused || isError) {
        HandadeulBorders.selectedWidth
    } else {
        HandadeulBorders.defaultWidth
    }

    val textColor = if (enabled) colorScheme.onSurface else extendedColors.textInactive
    val cursorColor = if (isError) colorScheme.error else colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) colorScheme.error else colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            textStyle = inputTextStyle.copy(color = textColor),
            cursorBrush = SolidColor(cursorColor),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused },
            decorationBox = { innerTextField ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = rowMinHeight),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = HandadeulSpacing.xs),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = inputTextStyle,
                                    color = extendedColors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }

                        if (showClearButton && enabled && value.isNotEmpty()) {
                            IconButton(
                                onClick = { onValueChange("") },
                                modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_close),
                                    contentDescription = clearContentDescription,
                                    modifier = Modifier.size(HandadeulSizes.iconInline),
                                    tint = extendedColors.textMuted,
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = underlineThickness,
                        color = underlineColor,
                    )
                }
            },
        )

        if (supportingText != null) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) colorScheme.error else extendedColors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun HandadeulTextFieldLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
            ) {
                HandadeulTextField(
                    value = "",
                    onValueChange = {},
                    label = "설교 제목",
                    placeholder = "제목을 입력해보세요",
                )
                HandadeulTextField(
                    value = "Эхлэл 1:1",
                    onValueChange = {},
                    label = "퀵점프 검색",
                    placeholder = "창 1:1",
                )
                HandadeulTextField(
                    value = "0",
                    onValueChange = {},
                    label = "하루 읽을 장 수",
                    placeholder = "1~50",
                    supportingText = "1장 이상 입력해주세요.",
                    isError = true,
                )
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulTextFieldDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.lg),
            ) {
                HandadeulTextField(
                    value = "",
                    onValueChange = {},
                    label = "설교자",
                    placeholder = "설교자 이름을 입력하세요",
                )
                HandadeulTextField(
                    value = "주일 2부 예배 설교",
                    onValueChange = {},
                    label = "설교 제목",
                    placeholder = "제목을 입력해보세요",
                )
            }
        }
    }
}
