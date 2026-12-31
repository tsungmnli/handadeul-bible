package com.tsungmn.handadeulbible.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

/**
 * 한다들성경 공통 모션 토큰 (절제된 Apple / 에디토리얼 크래프트)
 * - 모든 프레스 스케일은 GPU graphicsLayer에서만 처리하여 레이아웃 리플로우/재구성을 방지합니다.
 */
object HandadeulMotion {
    val EaseOutStrong: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    const val DurationInstant: Int = 110
    const val DurationFast: Int = 150
    const val DurationStandard: Int = 200
    const val DurationSheet: Int = 240

    const val PressScale: Float = 0.97f
    const val PressScaleSubtle: Float = 0.985f

    val SpringSnappy = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun colorSpec(): TweenSpec<Color> = tween(
        durationMillis = DurationFast,
        easing = EaseOutStrong,
    )
}

/**
 * 누름 시 미세한 GPU 스케일 피드백을 제공합니다.
 */
@Composable
fun Modifier.handadeulPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    targetScale: Float = HandadeulMotion.PressScale,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) targetScale else 1f,
        animationSpec = HandadeulMotion.SpringSnappy,
        label = "handadeulPressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
