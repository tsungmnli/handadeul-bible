package com.tsungmn.handadeulbible.core.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RecorderState {
    IDLE,
    RECORDING,
    PAUSED,
    ERROR,
}

@Immutable
data class RecordingSessionSnapshot(
    val state: RecorderState = RecorderState.IDLE,
    val elapsedMs: Long = 0L,
    val amplitude: Float = 0f,
    val waveformHistory: List<Float> = emptyList(),
    val outputPath: String? = null,
    val errorMessage: String? = null,
)

@Immutable
data class PlaybackSnapshot(
    val audioPath: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val errorMessage: String? = null,
)

interface SermonAudioRecorder {
    val state: StateFlow<RecordingSessionSnapshot>
    fun hasMicrophonePermission(): Boolean
    fun start(recordingId: String): Boolean
    fun pause()
    fun resume()
    fun stop(): RecordingSessionSnapshot
    fun cancel()
}

interface SermonAudioPlayer {
    val state: StateFlow<PlaybackSnapshot>
    fun play(audioPath: String, startPositionMs: Long = 0L)
    fun pause()
    fun resume()
    fun seekTo(positionMs: Long)
    fun setSpeed(speed: Float)
    fun stop()
}

class SimulatedSermonAudioRecorder : SermonAudioRecorder {
    private val _state = MutableStateFlow(RecordingSessionSnapshot())
    override val state: StateFlow<RecordingSessionSnapshot> = _state.asStateFlow()

    override fun hasMicrophonePermission(): Boolean = true

    override fun start(recordingId: String): Boolean {
        _state.value = RecordingSessionSnapshot(
            state = RecorderState.RECORDING,
            elapsedMs = 0L,
            amplitude = 0.25f,
            waveformHistory = List(16) { 0.2f },
            outputPath = "simulated://sermons/$recordingId.m4a",
        )
        return true
    }

    override fun pause() {
        if (_state.value.state == RecorderState.RECORDING) {
            _state.value = _state.value.copy(state = RecorderState.PAUSED, amplitude = 0f)
        }
    }

    override fun resume() {
        if (_state.value.state == RecorderState.PAUSED) {
            _state.value = _state.value.copy(state = RecorderState.RECORDING, amplitude = 0.25f)
        }
    }

    override fun stop(): RecordingSessionSnapshot {
        val result = _state.value.copy(state = RecorderState.IDLE, amplitude = 0f)
        _state.value = RecordingSessionSnapshot()
        return result
    }

    override fun cancel() {
        _state.value = RecordingSessionSnapshot()
    }
}

class SimulatedSermonAudioPlayer : SermonAudioPlayer {
    private val _state = MutableStateFlow(PlaybackSnapshot())
    override val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    override fun play(audioPath: String, startPositionMs: Long) {
        _state.value = PlaybackSnapshot(
            audioPath = audioPath,
            isPlaying = true,
            positionMs = startPositionMs,
            durationMs = 180_000L,
            speed = _state.value.speed,
        )
    }

    override fun pause() {
        _state.value = _state.value.copy(isPlaying = false)
    }

    override fun resume() {
        _state.value = _state.value.copy(isPlaying = true)
    }

    override fun seekTo(positionMs: Long) {
        _state.value = _state.value.copy(positionMs = positionMs.coerceAtLeast(0L))
    }

    override fun setSpeed(speed: Float) {
        _state.value = _state.value.copy(speed = speed)
    }

    override fun stop() {
        _state.value = PlaybackSnapshot(speed = _state.value.speed)
    }
}

expect fun createPlatformSermonAudioRecorder(): SermonAudioRecorder

expect fun createPlatformSermonAudioPlayer(): SermonAudioPlayer

@Composable
expect fun rememberMicrophonePermissionRequester(
    onResult: (granted: Boolean) -> Unit,
): () -> Unit
