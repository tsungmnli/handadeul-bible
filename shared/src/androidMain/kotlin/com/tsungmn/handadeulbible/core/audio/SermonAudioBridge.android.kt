package com.tsungmn.handadeulbible.core.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Process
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
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

private const val MAX_WAVEFORM_BARS = 36
private const val RECORDER_TICK_MS = 120L
private const val PLAYER_TICK_MS = 200L
private const val AAC_BIT_RATE = 64_000
private const val AAC_MAX_INPUT_SIZE = 16_384
private const val VOICE_RMS_THRESHOLD = 450f
private const val AMPLITUDE_NORM_DENOM = 7_500f
private const val CODEC_DEQUEUE_TIMEOUT_US = 10_000L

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

    // 단일 마이크 AudioRecord → MediaCodec(AAC) + MediaMuxer(.m4a) 파이프라인 상태
    private val isRecordingFlag = AtomicBoolean(false)
    private val isPausedFlag = AtomicBoolean(false)

    @Volatile
    private var activeAudioRecord: AudioRecord? = null
    private var pcmRecorderThread: Thread? = null
    private var usingPcmPipeline: Boolean = false

    @Volatile
    private var latestAmplitude: Float = 0.06f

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

        if (startPcmAacPipeline(file)) {
            usingPcmPipeline = true
            accumulatedMs = 0L
            segmentStartElapsedMs = SystemClock.elapsedRealtime()
            latestAmplitude = 0.06f
            _state.value = RecordingSessionSnapshot(
                state = RecorderState.RECORDING,
                elapsedMs = 0L,
                amplitude = 0f,
                waveformHistory = List(MAX_WAVEFORM_BARS) { 0.08f },
                outputPath = file.absolutePath,
            )
            SermonRecordingForegroundService.start(context)
            startTicker()
            return true
        }

        // 기기 호환성 폴백: AudioRecord/MediaCodec 초기화 실패 시 기존 MediaRecorder 사용
        usingPcmPipeline = false
        AndroidLivePcmBus.reset()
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

    private fun startPcmAacPipeline(file: File): Boolean {
        val sampleRate = AndroidLivePcmBus.PCM_SAMPLE_RATE
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
        if (minBuf <= 0) return false
        val bufferSize = maxOf(minBuf * 2, 4_096)

        var audioRecord: AudioRecord? = null
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null

        return try {
            val primary = createAudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, sampleRate, channelConfig, encoding, bufferSize)
            audioRecord = if (primary?.state == AudioRecord.STATE_INITIALIZED) {
                primary
            } else {
                ignoreErrors { primary?.release() }
                createAudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, channelConfig, encoding, bufferSize)
            }
            val ar = audioRecord ?: return false
            if (ar.state != AudioRecord.STATE_INITIALIZED) {
                ignoreErrors { ar.release() }
                return false
            }

            val format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                sampleRate,
                AndroidLivePcmBus.PCM_CHANNEL_COUNT,
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, AAC_BIT_RATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, AAC_MAX_INPUT_SIZE)
            }
            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            codec = encoder
            val mp4Muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = mp4Muxer

            ar.startRecording()
            if (ar.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                ignoreErrors { ar.release() }
                ignoreErrors { encoder.stop() }
                ignoreErrors { encoder.release() }
                ignoreErrors { mp4Muxer.release() }
                return false
            }

            activeAudioRecord = ar
            isRecordingFlag.set(true)
            isPausedFlag.set(false)
            AndroidLivePcmBus.isRecordingPcmActive = true
            AndroidLivePcmBus.isRecordingPaused = false

            val thread = Thread({
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
                runPcmEncodeLoop(ar, encoder, mp4Muxer, sampleRate, bufferSize)
            }, "HandadeulPcmRecorder")
            pcmRecorderThread = thread
            thread.start()
            true
        } catch (_: Throwable) {
            AndroidLivePcmBus.reset()
            isRecordingFlag.set(false)
            isPausedFlag.set(false)
            ignoreErrors { audioRecord?.stop() }
            ignoreErrors { audioRecord?.release() }
            ignoreErrors { codec?.stop() }
            ignoreErrors { codec?.release() }
            ignoreErrors { muxer?.release() }
            activeAudioRecord = null
            false
        }
    }

    @Suppress("MissingPermission")
    private fun createAudioRecord(
        source: Int,
        sampleRate: Int,
        channelConfig: Int,
        encoding: Int,
        bufferSize: Int,
    ): AudioRecord? = runCatching {
        AudioRecord(source, sampleRate, channelConfig, encoding, bufferSize)
    }.getOrNull()

    private fun runPcmEncodeLoop(
        audioRecord: AudioRecord,
        codec: MediaCodec,
        muxer: MediaMuxer,
        sampleRate: Int,
        bufferSize: Int,
    ) {
        val readBuf = ByteArray(bufferSize)
        val bufferInfo = MediaCodec.BufferInfo()
        var muxerTrackIndex = -1
        var muxerStarted = false
        var totalEncodedSamples = 0L

        fun drainEncoder(endOfStream: Boolean) {
            var eosRetryCount = 0
            while (true) {
                val outIndex = codec.dequeueOutputBuffer(
                    bufferInfo,
                    if (endOfStream) CODEC_DEQUEUE_TIMEOUT_US else 0L,
                )
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) return
                        eosRetryCount += 1
                        if (eosRetryCount > 30) break
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            muxerTrackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIndex >= 0 -> {
                        eosRetryCount = 0
                        val outBuf = codec.getOutputBuffer(outIndex)
                        if (outBuf != null &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                            bufferInfo.size > 0 &&
                            muxerStarted
                        ) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(muxerTrackIndex, outBuf, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            return
                        }
                    }
                    else -> return
                }
            }
        }

        try {
            while (isRecordingFlag.get()) {
                if (isPausedFlag.get()) {
                    ignoreErrors { Thread.sleep(25L) }
                    continue
                }
                val readBytes = runCatching { audioRecord.read(readBuf, 0, readBuf.size) }.getOrDefault(0)
                if (readBytes <= 0 || isPausedFlag.get() || !isRecordingFlag.get()) continue

                val rms = computePcm16Rms(readBuf, readBytes)
                latestAmplitude = (rms / AMPLITUDE_NORM_DENOM).coerceIn(0.06f, 1.0f)
                val hasVoice = rms > VOICE_RMS_THRESHOLD

                // 동일 PCM 프레임을 STT 파이프 소비자로 복제 분배
                AndroidLivePcmBus.dispatchPcm(readBuf.copyOf(readBytes), readBytes, hasVoice)

                // 청크 단위로 MediaCodec 입력 버퍼에 기록 (샘플 기반 단조 증가 PTS + 스핀 방지)
                var offset = 0
                var stalledAttempts = 0
                while (offset < readBytes && isRecordingFlag.get()) {
                    val inIndex = codec.dequeueInputBuffer(CODEC_DEQUEUE_TIMEOUT_US)
                    if (inIndex >= 0) {
                        stalledAttempts = 0
                        val inputBuf = codec.getInputBuffer(inIndex) ?: break
                        inputBuf.clear()
                        val remaining = readBytes - offset
                        val chunkLen = minOf(remaining, inputBuf.remaining())
                        inputBuf.put(readBuf, offset, chunkLen)
                        val ptsUs = totalEncodedSamples * 1_000_000L / sampleRate
                        codec.queueInputBuffer(inIndex, 0, chunkLen, ptsUs, 0)
                        totalEncodedSamples += (chunkLen / 2L)
                        offset += chunkLen
                    } else {
                        stalledAttempts += 1
                        if (stalledAttempts > 12) break
                    }
                    drainEncoder(endOfStream = false)
                }
            }

            // EOS 플러시
            val eosIndex = codec.dequeueInputBuffer(CODEC_DEQUEUE_TIMEOUT_US)
            if (eosIndex >= 0) {
                val ptsUs = totalEncodedSamples * 1_000_000L / sampleRate
                codec.queueInputBuffer(eosIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
            drainEncoder(endOfStream = true)
        } catch (_: Throwable) {
            // 안전한 종료 보장
        } finally {
            AndroidLivePcmBus.reset()
            ignoreErrors { audioRecord.stop() }
            ignoreErrors { audioRecord.release() }
            if (activeAudioRecord === audioRecord) {
                activeAudioRecord = null
            }
            ignoreErrors { codec.stop() }
            ignoreErrors { codec.release() }
            if (muxerStarted) {
                ignoreErrors { muxer.stop() }
            }
            ignoreErrors { muxer.release() }
        }
    }

    private fun computePcm16Rms(buffer: ByteArray, length: Int): Float {
        val sampleCount = length / 2
        if (sampleCount <= 0) return 0f
        var sumSq = 0.0
        var i = 0
        while (i + 1 < length) {
            val lo = buffer[i].toInt() and 0xFF
            val hi = buffer[i + 1].toInt()
            val sample = ((hi shl 8) or lo).toShort().toDouble()
            sumSq += sample * sample
            i += 2
        }
        return sqrt(sumSq / sampleCount).toFloat()
    }

    override fun pause() {
        if (_state.value.state != RecorderState.RECORDING) return
        if (usingPcmPipeline) {
            isPausedFlag.set(true)
            AndroidLivePcmBus.isRecordingPaused = true
            ignoreErrors { activeAudioRecord?.stop() }
            accumulatedMs += (SystemClock.elapsedRealtime() - segmentStartElapsedMs).coerceAtLeast(0L)
            tickerJob?.cancel()
            latestAmplitude = 0.06f
            _state.value = _state.value.copy(
                state = RecorderState.PAUSED,
                elapsedMs = accumulatedMs,
                amplitude = 0f,
            )
            return
        }
        val recorder = mediaRecorder ?: return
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
        if (_state.value.state != RecorderState.PAUSED) return
        if (usingPcmPipeline) {
            ignoreErrors { activeAudioRecord?.startRecording() }
            isPausedFlag.set(false)
            AndroidLivePcmBus.isRecordingPaused = false
            segmentStartElapsedMs = SystemClock.elapsedRealtime()
            _state.value = _state.value.copy(state = RecorderState.RECORDING)
            startTicker()
            return
        }
        val recorder = mediaRecorder ?: return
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
        stopPcmOrFallbackRecorder()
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
        stopPcmOrFallbackRecorder()
        SermonRecordingForegroundService.stop(context)
        ignoreErrors { outputFile?.delete() }
        outputFile = null
        accumulatedMs = 0L
        _state.value = RecordingSessionSnapshot()
    }

    private fun stopPcmOrFallbackRecorder() {
        if (usingPcmPipeline) {
            isRecordingFlag.set(false)
            isPausedFlag.set(false)
            AndroidLivePcmBus.reset()
            ignoreErrors { activeAudioRecord?.stop() }
            ignoreErrors { pcmRecorderThread?.join(1_500L) }
            pcmRecorderThread = null
            usingPcmPipeline = false
        } else {
            ignoreErrors { mediaRecorder?.stop() }
        }
        releaseRecorder()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive && _state.value.state == RecorderState.RECORDING) {
                val nowElapsed = accumulatedMs +
                    (SystemClock.elapsedRealtime() - segmentStartElapsedMs).coerceAtLeast(0L)
                val normalized = if (usingPcmPipeline) {
                    latestAmplitude
                } else {
                    val rawAmp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    (rawAmp / 22_000f).coerceIn(0.06f, 1.0f)
                }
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
        isRecordingFlag.set(false)
        isPausedFlag.set(false)
        AndroidLivePcmBus.reset()
        ignoreErrors { mediaRecorder?.reset() }
        ignoreErrors { mediaRecorder?.release() }
        mediaRecorder = null
        pcmRecorderThread = null
        usingPcmPipeline = false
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
