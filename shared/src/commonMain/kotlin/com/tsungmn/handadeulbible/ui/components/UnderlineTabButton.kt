package com.tsungmn.handadeulbible.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulBorders
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme

/**
 * 한다들성경 밑줄 탭 버튼 (Figma: 아래 밑줄 버튼)
 * - WCAG AA 대비 개선: 비활성 라벨에 extended.textMuted 사용
 * - 최소 터치 높이 48dp 확보, 긴 다국어 라벨 말줄임 안전 처리
 */
@Composable
fun UnderlineTabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors

    val textColor by animateColorAsState(
        targetValue = when {
            !enabled -> extendedColors.textInactive
            selected -> colorScheme.primary
            else -> extendedColors.textMuted
        },
        label = "underlineTabTextColor",
    )
    val indicatorColor by animateColorAsState(
        targetValue = if (selected && enabled) colorScheme.primary else Color.Transparent,
        label = "underlineTabIndicatorColor",
    )

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = HandadeulSizes.minTouchTarget)
            .clickable(
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .padding(
                    horizontal = HandadeulSpacing.sm,
                    vertical = HandadeulSpacing.sm,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HandadeulSizes.indicatorHeight)
                .background(indicatorColor),
        )
    }
}

/**
 * 여러 개의 UnderlineTabButton을 깔끔하게 정렬하는 탭 행 컨테이너
 */
@Composable
fun HandadeulUnderlineTabRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            content = content,
        )
        HorizontalDivider(
            thickness = HandadeulBorders.defaultWidth,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Preview
@Composable
private fun UnderlineTabButtonLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HandadeulUnderlineTabRow(modifier = Modifier.padding(horizontal = HandadeulSpacing.lg)) {
                UnderlineTabButton(
                    text = "성경순",
                    selected = true,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
                UnderlineTabButton(
                    text = "가나다순",
                    selected = false,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Preview
@Composable
private fun UnderlineTabButtonDarkMongolianPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HandadeulUnderlineTabRow(modifier = Modifier.padding(horizontal = HandadeulSpacing.lg)) {
                UnderlineTabButton(
                    text = "Бүлэг",
                    selected = false,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
                UnderlineTabButton(
                    text = "Үсгээр",
                    selected = true,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
                UnderlineTabButton(
                    text = "Шүүлт",
                    selected = false,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
