package com.tsungmn.handadeulbible.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_save
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * 한다들성경 공통 모달 바텀시트 (Figma: 녹음 완료/취소/설교자/제목, 장 수 직접입력, 통독 알림 설정 오버레이)
 * - 상단 라운딩 30dp, 수평 패딩 25dp, 수직 패딩 30dp
 * - imePadding + navigationBarsPadding 내장으로 키보드에 입력창이 가려지지 않음
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HandadeulBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    isFormSheet: Boolean = false,
    iconRes: DrawableResource? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val containerColor = if (isFormSheet) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.surface
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = HandadeulRadii.SheetTop,
        containerColor = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = MaterialTheme.colorScheme.scrim,
        tonalElevation = HandadeulElevation.flat,
        dragHandle = { HandadeulSheetDragHandle() },
        modifier = modifier,
    ) {
        HandadeulBottomSheetContent(
            isFormSheet = isFormSheet,
            iconRes = iconRes,
            iconTint = iconTint,
            title = title,
            content = content,
        )
    }
}

@Composable
internal fun HandadeulBottomSheetContent(
    isFormSheet: Boolean = false,
    iconRes: DrawableResource? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .horizontalSafeDrawingPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = HandadeulSpacing.overlayHorizontal,
                end = HandadeulSpacing.overlayHorizontal,
                top = HandadeulSpacing.md,
                bottom = HandadeulSpacing.lg,
            ),
        horizontalAlignment = if (isFormSheet) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            if (isFormSheet) HandadeulSpacing.md else HandadeulSpacing.sm,
        ),
    ) {
        if (iconRes != null || title != null) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = if (isFormSheet) Alignment.Start else Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                if (iconRes != null) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(HandadeulSizes.iconChrome),
                        tint = iconTint,
                    )
                }
                if (title != null) {
                    Text(
                        text = title,
                        style = if (isFormSheet) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = if (isFormSheet) TextAlign.Start else TextAlign.Center,
                    )
                }
            }
        }
        content()
    }
}

@Composable
private fun HandadeulSheetDragHandle() {
    Box(
        modifier = Modifier
            .padding(top = HandadeulSpacing.sm, bottom = HandadeulSpacing.xs)
            .size(
                width = HandadeulSizes.sheetHandleWidth,
                height = HandadeulSizes.sheetHandleHeight,
            )
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

/**
 * 바텀시트 하단 취소 / 확인 1:1 분할 버튼 행 (r=12dp, gap=5dp)
 */
@Composable
fun HandadeulSheetActionRow(
    cancelText: String,
    confirmText: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    isDestructive: Boolean = false,
    isConfirmLoading: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
    ) {
        HandadeulButton(
            text = cancelText,
            onClick = onCancel,
            variant = HandadeulButtonVariant.Cancel,
            compactShape = true,
            modifier = Modifier.weight(1f),
        )
        HandadeulButton(
            text = confirmText,
            onClick = onConfirm,
            variant = when {
                !confirmEnabled -> HandadeulButtonVariant.Disabled
                isDestructive -> HandadeulButtonVariant.Destructive
                else -> HandadeulButtonVariant.Confirm
            },
            enabled = confirmEnabled,
            isLoading = isConfirmLoading,
            compactShape = true,
            modifier = Modifier.weight(1f),
        )
    }
}

@Preview
@Composable
private fun HandadeulBottomSheetConfirmLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(
            shape = HandadeulRadii.SheetTop,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HandadeulSheetDragHandle()
                HandadeulBottomSheetContent(
                    iconRes = Res.drawable.ic_save,
                    title = "녹음을 종료하고 진행 상황을 저장할까요?",
                ) {
                    Spacer(modifier = Modifier.height(HandadeulSpacing.sm))
                    HandadeulSheetActionRow(
                        cancelText = "취소",
                        confirmText = "저장",
                        onCancel = {},
                        onConfirm = {},
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun HandadeulBottomSheetFormDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(
            shape = HandadeulRadii.SheetTop,
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HandadeulSheetDragHandle()
                HandadeulBottomSheetContent(
                    isFormSheet = true,
                    title = "설교자 입력",
                ) {
                    HandadeulTextField(
                        value = "김목사님",
                        onValueChange = {},
                        placeholder = "설교자 이름을 입력하세요",
                    )
                    HandadeulSheetActionRow(
                        cancelText = "취소",
                        confirmText = "확인",
                        onCancel = {},
                        onConfirm = {},
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 720, heightDp = 360)
@Composable
private fun HandadeulBottomSheetLandscapeDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(
            shape = HandadeulRadii.SheetTop,
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HandadeulSheetDragHandle()
                HandadeulBottomSheetContent(
                    isFormSheet = true,
                    title = "창 1 · 탭 관리",
                ) {
                    HandadeulSheetActionRow(
                        cancelText = "취소",
                        confirmText = "확인",
                        onCancel = {},
                        onConfirm = {},
                    )
                }
            }
        }
    }
}
