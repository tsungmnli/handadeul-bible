package com.tsungmn.handadeulbible.core.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import com.tsungmn.handadeulbible.core.database.HandadeulAndroidContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

private const val MAX_WAVEFORM_BARS = 36
private const val RECORDER_TICK_MS = 120L
private const val PLAYER_TICK_MS = 200L

private inline fun ignoreErrors(block: () -> Unit) {
    try {
        block()
    } catch (_: Throwable) {
        // Ignore teardown / state race errors during recorder & player lifecycle.
    }
}

class AndroidSermonAudioRecorder(
    private val context: Context,
) : SermonAudioRecorder {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(RecordingSessionSnapshot())
    override val state: StateFlow<RecordingSessionSnapshot> = _state.asStateFlow()

    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var tickerJob: Job? = null
    private var accumulatedMs: Long = 0L
    private var segmentStartElapsedMs: Long = 0L

    override fun hasMicrophonePermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override fun start(recordingId: String): Boolean {
        if (!hasMicrophonePermission()) {
            _state.value = RecordingSessionSnapshot(
                state = RecorderState.ERROR,
                errorMessage = "마이크 권한이 필요합니다.",
            )
            return false
        }

        releaseRecorder()
        val dir = File(context.filesDir, "sermons").apply { mkdirs() }
        val file = File(dir, "$recordingId.m4a")
        outputFile = file

        return runCatching {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            accumulatedMs = 0L
            segmentStartElapsedMs = SystemClock.elapsedRealtime()
            _state.value = RecordingSessionSnapshot(
                state = RecorderState.RECORDING,
                elapsedMs = 0L,
                amplitude = 0f,
                waveformHistory = List(MAX_WAVEFORM_BARS) { 0.08f },
                outputPath = file.absolutePath,
            )
            SermonRecordingForegroundService.start(context)
            startTicker()
            true
        }.getOrElse { err ->
            releaseRecorder()
            _state.value = RecordingSessionSnapshot(
                state = RecorderState.ERROR,
                errorMessage = err.message ?: "녹음을 시작할 수 없습니다.",
            )
            false
        }
    }

    override fun pause() {
        val recorder = mediaRecorder ?: return
        if (_state.value.state != RecorderState.RECORDING) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            ignoreErrors {
                recorder.pause()
                accumulatedMs += (SystemClock.elapsedRealtime() - segmentStartElapsedMs).coerceAtLeast(0L)
                tickerJob?.cancel()
                _state.value = _state.value.copy(
                    state = RecorderState.PAUSED,
                    elapsedMs = accumulatedMs,
                    amplitude = 0f,
                )
            }
        }
    }

    override fun resume() {
        val recorder = mediaRecorder ?: return
        if (_state.value.state != RecorderState.PAUSED) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            ignoreErrors {
                recorder.resume()
                segmentStartElapsedMs = SystemClock.elapsedRealtime()
                _state.value = _state.value.copy(state = RecorderState.RECORDING)
                startTicker()
            }
        }
    }

    override fun stop(): RecordingSessionSnapshot {
        tickerJob?.cancel()
        val finalElapsed = if (_state.value.state == RecorderState.RECORDING) {
            accumulatedMs + (SystemClock.elapsedRealtime() - segmentStartElapsedMs).coerceAtLeast(0L)
        } else {
            accumulatedMs
        }
        val path = outputFile?.absolutePath
        ignoreErrors { mediaRecorder?.stop() }
        releaseRecorder()
        SermonRecordingForegroundService.stop(context)

        val result = RecordingSessionSnapshot(
            state = RecorderState.IDLE,
            elapsedMs = finalElapsed,
            amplitude = 0f,
            outputPath = path,
        )
        _state.value = RecordingSessionSnapshot()
        accumulatedMs = 0L
        return result
    }

    override fun cancel() {
        tickerJob?.cancel()
        ignoreErrors { mediaRecorder?.stop() }
        releaseRecorder()
        SermonRecordingForegroundService.stop(context)
        ignoreErrors { outputFile?.delete() }
        outputFile = null
        accumulatedMs = 0L
        _state.value = RecordingSessionSnapshot()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive && _state.value.state == RecorderState.RECORDING) {
                val nowElapsed = accumulatedMs +
                    (SystemClock.elapsedRealtime() - segmentStartElapsedMs).coerceAtLeast(0L)
                val rawAmp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (rawAmp / 22_000f).coerceIn(0.06f, 1.0f)
                val updatedHistory = (_state.value.waveformHistory + normalized).takeLast(MAX_WAVEFORM_BARS)
                _state.value = _state.value.copy(
                    elapsedMs = nowElapsed,
                    amplitude = normalized,
                    waveformHistory = updatedHistory,
                )
                delay(RECORDER_TICK_MS)
            }
        }
    }

    private fun releaseRecorder() {
        ignoreErrors { mediaRecorder?.reset() }
        ignoreErrors { mediaRecorder?.release() }
        mediaRecorder = null
    }
}

class AndroidSermonAudioPlayer : SermonAudioPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlaybackSnapshot())
    override val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    override fun play(audioPath: String, startPositionMs: Long) {
        val file = File(audioPath)
        if (!file.exists()) {
            _state.value = PlaybackSnapshot(
                audioPath = audioPath,
                isPlaying = false,
                speed = _state.value.speed,
                errorMessage = "녹음 파일을 찾을 수 없습니다.",
            )
            return
        }

        val currentSpeed = _state.value.speed
        releasePlayer()
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                if (startPositionMs > 0L) {
                    seekTo(startPositionMs.toInt().coerceIn(0, duration))
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && currentSpeed != 1.0f) {
                    playbackParams = playbackParams.setSpeed(currentSpeed)
                }
                setOnCompletionListener {
                    tickerJob?.cancel()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = 0L,
                    )
                }
                start()
            }
            mediaPlayer = player
            _state.value = PlaybackSnapshot(
                audioPath = audioPath,
                isPlaying = true,
                positionMs = player.currentPosition.toLong(),
                durationMs = player.duration.toLong().coerceAtLeast(0L),
                speed = currentSpeed,
                errorMessage = null,
            )
            startTicker()
        }.onFailure { err ->
            releasePlayer()
            _state.value = PlaybackSnapshot(
                audioPath = audioPath,
                isPlaying = false,
                speed = currentSpeed,
                errorMessage = err.message ?: "오디오를 재생할 수 없습니다.",
            )
        }
    }

    override fun pause() {
        val player = mediaPlayer ?: return
        ignoreErrors {
            if (player.isPlaying) {
                player.pause()
                tickerJob?.cancel()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    positionMs = player.currentPosition.toLong(),
                )
            }
        }
    }

    override fun resume() {
        val player = mediaPlayer ?: return
        ignoreErrors {
            player.start()
            _state.value = _state.value.copy(isPlaying = true)
            startTicker()
        }
    }

    override fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: run {
            _state.value = _state.value.copy(positionMs = positionMs.coerceAtLeast(0L))
            return
        }
        val clamped = positionMs.coerceIn(0L, player.duration.toLong().coerceAtLeast(0L))
        ignoreErrors {
            player.seekTo(clamped.toInt())
            _state.value = _state.value.copy(positionMs = clamped)
        }
    }

    override fun setSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.5f)
        _state.value = _state.value.copy(speed = safeSpeed)
        val player = mediaPlayer ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ignoreErrors {
                val wasPlaying = player.isPlaying
                player.playbackParams = player.playbackParams.setSpeed(safeSpeed)
                if (!wasPlaying) player.pause()
            }
        }
    }

    override fun stop() {
        tickerJob?.cancel()
        val speed = _state.value.speed
        releasePlayer()
        _state.value = PlaybackSnapshot(speed = speed)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer ?: break
                if (player.isPlaying) {
                    _state.value = _state.value.copy(
                        positionMs = player.currentPosition.toLong().coerceAtLeast(0L),
                        durationMs = player.duration.toLong().coerceAtLeast(0L),
                    )
                }
                delay(PLAYER_TICK_MS)
            }
        }
    }

    private fun releasePlayer() {
        tickerJob?.cancel()
        ignoreErrors { mediaPlayer?.stop() }
        ignoreErrors { mediaPlayer?.release() }
        mediaPlayer = null
    }
}

actual fun createPlatformSermonAudioRecorder(): SermonAudioRecorder {
    val context = HandadeulAndroidContext.getOrNull() ?: return SimulatedSermonAudioRecorder()
    return AndroidSermonAudioRecorder(context)
}

actual fun createPlatformSermonAudioPlayer(): SermonAudioPlayer {
    return if (HandadeulAndroidContext.getOrNull() != null) {
        AndroidSermonAudioPlayer()
    } else {
        SimulatedSermonAudioPlayer()
    }
}

@Composable
actual fun rememberMicrophonePermissionRequester(
    onResult: (granted: Boolean) -> Unit,
): () -> Unit {
    val currentOnResult = rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        currentOnResult.value(granted)
    }
    return {
        launcher.launch(Manifest.permission.RECORD_AUDIO)
    }
}
