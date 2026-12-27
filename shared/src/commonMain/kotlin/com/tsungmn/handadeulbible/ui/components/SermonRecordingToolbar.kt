package com.tsungmn.handadeulbible.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import com.tsungmn.handadeulbible.ui.theme.HandadeulElevation
import com.tsungmn.handadeulbible.ui.theme.HandadeulRadii
import com.tsungmn.handadeulbible.ui.theme.HandadeulSizes
import com.tsungmn.handadeulbible.ui.theme.HandadeulSpacing
import com.tsungmn.handadeulbible.ui.theme.HandadeulTheme
import handadeul_bible.shared.generated.resources.Res
import handadeul_bible.shared.generated.resources.ic_bookmark
import handadeul_bible.shared.generated.resources.ic_pause
import handadeul_bible.shared.generated.resources.ic_play_arrow
import handadeul_bible.shared.generated.resources.ic_stop
import org.jetbrains.compose.resources.painterResource

/**
 * 설교 녹음 진행 상태 (Figma: 설교 녹음 툴바)
 */
enum class RecordingStatus {
    Recording,
    Paused,
}

/**
 * 설교 녹음 툴바 (Figma: 설교 녹음 툴바)
 * - 고정폭 숫자(tnum)로 녹음 타이머가 흔들리지 않음
 * - 원탭 타임스탬프 북마크 슬롯 지원 (Zero-Friction 녹음 흐름)
 */
@Composable
fun SermonRecordingToolbar(
    status: RecordingStatus,
    elapsedTimeText: String,
    onTogglePauseResume: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBookmarkTimestamp: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = HandadeulTheme.colors
    val isRecording = status == RecordingStatus.Recording

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = HandadeulSizes.recordingToolbarHeight),
        shape = HandadeulRadii.Pill,
        color = colorScheme.primaryContainer,
        contentColor = colorScheme.onPrimaryContainer,
        tonalElevation = HandadeulElevation.flat,
        shadowElevation = HandadeulElevation.flat,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HandadeulSpacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 내부 흰색(surface) 상태/타이머 필
            Surface(
                shape = HandadeulRadii.Pill,
                color = colorScheme.surface,
                contentColor = colorScheme.onSurface,
                tonalElevation = HandadeulElevation.flat,
                shadowElevation = HandadeulElevation.flat,
                modifier = Modifier.defaultMinSize(minHeight = HandadeulSizes.minTouchTarget),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = HandadeulSpacing.md,
                        vertical = HandadeulSpacing.sm,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(HandadeulSizes.recordingStatusDotSize)
                            .clip(CircleShape)
                            .background(
                                if (isRecording) extendedColors.recordingAccent
                                else extendedColors.textMuted,
                            ),
                    )
                    Text(
                        text = elapsedTimeText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = colorScheme.onSurface,
                    )
                }
            }

            // 컨트롤 영역 (48dp 최소 터치 타깃)
            Row(
                horizontalArrangement = Arrangement.spacedBy(HandadeulSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBookmarkTimestamp != null) {
                    IconButton(
                        onClick = onBookmarkTimestamp,
                        modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_bookmark),
                            contentDescription = "현재 시점 북마크",
                            modifier = Modifier.size(HandadeulSizes.iconDefault),
                            tint = colorScheme.onPrimaryContainer,
                        )
                    }
                }
                IconButton(
                    onClick = onTogglePauseResume,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isRecording) Res.drawable.ic_pause else Res.drawable.ic_play_arrow,
                        ),
                        contentDescription = if (isRecording) "일시정지" else "계속 녹음",
                        modifier = Modifier.size(HandadeulSizes.iconChrome),
                        tint = colorScheme.onPrimaryContainer,
                    )
                }
                IconButton(
                    onClick = onStopClick,
                    modifier = Modifier.size(HandadeulSizes.minTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_stop),
                        contentDescription = "녹음 종료",
                        modifier = Modifier.size(HandadeulSizes.iconChrome),
                        tint = extendedColors.recordingAccent,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun SermonRecordingToolbarLightPreview() {
    HandadeulTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                SermonRecordingToolbar(
                    status = RecordingStatus.Recording,
                    elapsedTimeText = "12:34",
                    onTogglePauseResume = {},
                    onStopClick = {},
                    onBookmarkTimestamp = {},
                )
                SermonRecordingToolbar(
                    status = RecordingStatus.Paused,
                    elapsedTimeText = "12:34",
                    onTogglePauseResume = {},
                    onStopClick = {},
                )
            }
        }
    }
}

@Preview
@Composable
private fun SermonRecordingToolbarDarkPreview() {
    HandadeulTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HandadeulSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(HandadeulSpacing.sm),
            ) {
                SermonRecordingToolbar(
                    status = RecordingStatus.Recording,
                    elapsedTimeText = "42:08",
                    onTogglePauseResume = {},
                    onStopClick = {},
                    onBookmarkTimestamp = {},
                )
            }
        }
    }
}
