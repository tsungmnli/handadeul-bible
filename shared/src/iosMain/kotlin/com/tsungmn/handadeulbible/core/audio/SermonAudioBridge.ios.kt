package com.tsungmn.handadeulbible.core.audio

import androidx.compose.runtime.Composable

actual fun createPlatformSermonAudioRecorder(): SermonAudioRecorder = SimulatedSermonAudioRecorder()

actual fun createPlatformSermonAudioPlayer(): SermonAudioPlayer = SimulatedSermonAudioPlayer()

@Composable
actual fun rememberMicrophonePermissionRequester(
    onResult: (granted: Boolean) -> Unit,
): () -> Unit = {
    onResult(true)
}
