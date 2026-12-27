package com.tsungmn.handadeulbible.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_add
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_check
import handadeul_bible.shared.generated.resources.ic_content_copy
import handadeul_bible.shared.generated.resources.ic_edit
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Immutable
data class FloatingDockAction(
    val iconRes: DrawableResource,
    val contentDescription: String,
    val isEmphasized: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * 2단 플로팅 버튼 (Figma: 2단 플로팅 버튼)
 * - 일반 카드와 달리 예외적으로 shadowElevation = 4dp를 허용하는 유일한 플로팅 도크 컴포넌트
 */
@Composable
fun TwoTierFloatingActionDock(
    actions: List<FloatingDockAction>,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.defaultMinSize(minHeight = HandadeulSizes.floatingDockHeight),
        shape = RoundedCornerShape(HandadeulRadii.md),
        color = colorScheme.primaryContainer,
        contentColor = colorScheme.onPrimaryContainer,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.floatingDock,
    ) {
        Row(
            modifier = Modifier.padding(HandadeulSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions.forEach { action ->
                val slotContainer = if (action.isEmphasized) {
                    colorScheme.surface
                } else {
                    colorScheme.primaryContainer
                }
                val iconTint = if (action.isEmphasized) {
                    colorScheme.onSurface
                } else {
                    colorScheme.onPrimaryContainer
                }

                Surface(
                    onClick = action.onClick,
                    shape = RoundedCornerShape(HandadeulRadii.md),
                    color = slotContainer,
                    contentColor = iconTint,
                    tonalElevation = HandadeulElevation.flat,
                    shadowElevation = HandadeulElevation.flat,
                    modifier = Modifier.size(HandadeulSizes.floatingDockItemSize),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(action.iconRes),
                            contentDescription = action.contentDescription,
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = iconTint,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun TwoTierFloatingActionDockLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(HandadeulSpacing.lg)) {
                TwoTierFloatingActionDock(
                    actions = listOf(
                        FloatingDockAction(Res.drawable.ic_content_copy, "복사", isEmphasized = true, onClick = {}),
                        FloatingDockAction(Res.drawable.ic_bookmark, "북마크", onClick = {}),
                        FloatingDockAction(Res.drawable.ic_edit, "메모", onClick = {}),
                    ),
                )
            }
        }
    }
}

@Preview
@Composable
private fun TwoTierFloatingActionDockDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(HandadeulSpacing.lg)) {
                TwoTierFloatingActionDock(
                    actions = listOf(
                        FloatingDockAction(Res.drawable.ic_check, "읽음 완료", isEmphasized = true, onClick = {}),
                        FloatingDockAction(Res.drawable.ic_add, "추가", onClick = {}),
                    ),
                )
            }
        }
    }
}
