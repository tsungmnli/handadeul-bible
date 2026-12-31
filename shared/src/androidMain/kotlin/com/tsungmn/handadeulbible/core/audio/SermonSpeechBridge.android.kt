package com.tsungmn.handadeulbible.core.audio

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.tsungmn.handadeulbible.core.database.HandadeulAndroidContext
import com.tsungmn.handadeulbible.domain.sermon.LiveTranscriptAggregator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val RESTART_DELAY_MS = 220L
private const val RESULT_RESTART_DELAY_MS = 260L
private const val SEGMENT_RESTART_DELAY_MS = 300L
private const val FALLBACK_RESTART_DELAY_MS = 350L
private const val RECOVERABLE_BASE_BACKOFF_MS = 450L
private const val MAX_RECOVERABLE_BACKOFF_MS = 4_000L
private const val PIPE_WATCHDOG_INTERVAL_MS = 4_000L
private const val PIPE_STALL_TIMEOUT_MS = 10_000L
private const val PIPE_SILENCE_WATCHDOG_MS = 10_000L
private const val PIPE_VOICE_RECENT_WINDOW_MS = 8_000L
private const val PIPE_QUEUE_CAPACITY = 64

private const val EXTRA_UNSTABLE_TEXT = "android.speech.extra.UNSTABLE_TEXT"
private const val ERROR_TOO_MANY_REQUESTS_COMPAT = 10
private const val ERROR_SERVER_DISCONNECTED_COMPAT = 11
private const val ERROR_LANGUAGE_NOT_SUPPORTED_COMPAT = 12
private const val ERROR_LANGUAGE_UNAVAILABLE_COMPAT = 13
private const val MAX_RECOVERABLE_RETRIES = 4

class AndroidSermonLiveSpeechEngine(
    private val context: Context,
) : SermonLiveSpeechEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(LiveSpeechSnapshot())
    override val state: StateFlow<LiveSpeechSnapshot> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var shouldListen: Boolean = false
    private var activeLanguageCode: String = "ko"
    private var useOnDeviceOnly: Boolean = true
    private var useSegmentedSessionForMic: Boolean = true
    private var isPipeModeActive: Boolean = false
    private var triedEngineSwitchInPipeMode: Boolean = false
    private var receivedAnyRecognitionInSession: Boolean = false
    private var lastRecognitionActivityAtMs: Long = 0L
    private var consecutiveRecoverableErrors: Int = 0
    private var activeSessionId: Long = 0L
    private var committedPhraseSeq: Long = 0L
    private var lastCommittedPhraseText: String = ""
    private var lastCommittedPhraseAtMs: Long = 0L

    // API 33+ EXTRA_AUDIO_SOURCE 파이프 리소스
    private var pipeReadFd: ParcelFileDescriptor? = null
    private var pipeWriteFd: ParcelFileDescriptor? = null
    private var pipeWriterThread: Thread? = null
    private var pipeWriterRunning: AtomicBoolean? = null

    private val pipeHealthWatchdog: Runnable = Runnable {
        if (!shouldListen || !isPipeModeActive) return@Runnable
        if (AndroidLivePcmBus.isRecordingPaused || !AndroidLivePcmBus.isRecordingPcmActive) {
            mainHandler.postDelayed(pipeHealthWatchdog, PIPE_WATCHDOG_INTERVAL_MS)
            return@Runnable
        }
        val now = SystemClock.elapsedRealtime()
        val lastVoiceAt = AndroidLivePcmBus.lastVoiceDetectedAtMs
        val recentlySpoke = lastVoiceAt > 0L && (now - lastVoiceAt) <= PIPE_VOICE_RECENT_WINDOW_MS
        val stalled = (now - lastRecognitionActivityAtMs) >= PIPE_STALL_TIMEOUT_MS
        val pipeDied = pipeWriterRunning?.get() == false

        if (pipeDied || (recentlySpoke && stalled)) {
            if (!receivedAnyRecognitionInSession && !triedEngineSwitchInPipeMode && hasAlternateEngine()) {
                triedEngineSwitchInPipeMode = true
                useOnDeviceOnly = !useOnDeviceOnly
            }
            commitPendingPartial()
            _state.value = _state.value.copy(
                engineName = engineLabel(),
                errorMessage = null,
            )
            scheduleRestart(recreateRecognizer = true, delayMs = FALLBACK_RESTART_DELAY_MS)
        } else {
            mainHandler.postDelayed(pipeHealthWatchdog, PIPE_WATCHDOG_INTERVAL_MS)
        }
    }

    override fun isAvailable(): Boolean {
        val onDevice = isOnDeviceAvailable()
        return onDevice || SpeechRecognizer.isRecognitionAvailable(context)
    }

    override fun start(languageCode: String, startDelayMs: Long): Boolean {
        activeLanguageCode = languageCode
        shouldListen = true
        useOnDeviceOnly = isOnDeviceAvailable()
        useSegmentedSessionForMic = true
        isPipeModeActive = canUsePcmPipeMode()
        triedEngineSwitchInPipeMode = false
        receivedAnyRecognitionInSession = false
        consecutiveRecoverableErrors = 0
        lastCommittedPhraseText = ""
        lastCommittedPhraseAtMs = 0L

        if (!isAvailable()) {
            shouldListen = false
            _state.value = LiveSpeechSnapshot(
                status = LiveSpeechStatus.UNAVAILABLE,
                languageCode = languageCode,
                errorMessage = "이 기기에서는 음성 인식을 사용할 수 없어요.",
            )
            return false
        }

        _state.value = LiveSpeechSnapshot(
            status = LiveSpeechStatus.LISTENING,
            languageCode = languageCode,
            committedText = "",
            partialText = "",
            engineName = engineLabel(),
            isSpeechDetected = false,
            errorMessage = null,
            lastCommittedPhrase = "",
            lastCommittedPhraseSeq = committedPhraseSeq,
        )
        mainHandler.removeCallbacksAndMessages(null)
        val delay = startDelayMs.coerceAtLeast(0L)
        if (delay > 0L) {
            mainHandler.postDelayed({ beginListeningInternal(recreateRecognizer = true) }, delay)
        } else {
            mainHandler.post { beginListeningInternal(recreateRecognizer = true) }
        }
        return true
    }

    override fun pause() {
        shouldListen = false
        activeSessionId += 1L
        mainHandler.removeCallbacksAndMessages(null)
        commitPendingPartial()
        _state.value = _state.value.copy(
            status = LiveSpeechStatus.PAUSED,
            partialText = "",
            isSpeechDetected = false,
        )
        mainHandler.post {
            closePipeInternal()
            destroyRecognizerInternal()
        }
    }

    override fun resume() {
        if (_state.value.status != LiveSpeechStatus.PAUSED) return
        shouldListen = true
        isPipeModeActive = canUsePcmPipeMode()
        consecutiveRecoverableErrors = 0
        _state.value = _state.value.copy(
            status = LiveSpeechStatus.LISTENING,
            isSpeechDetected = false,
            errorMessage = null,
        )
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.post { beginListeningInternal(recreateRecognizer = true) }
    }

    override fun stop(): String {
        shouldListen = false
        activeSessionId += 1L
        mainHandler.removeCallbacksAndMessages(null)
        val finalText = _state.value.fullText
        _state.value = LiveSpeechSnapshot(languageCode = activeLanguageCode)
        mainHandler.post {
            closePipeInternal()
            destroyRecognizerInternal()
        }
        return finalText
    }

    override fun cancel() {
        shouldListen = false
        activeSessionId += 1L
        mainHandler.removeCallbacksAndMessages(null)
        _state.value = LiveSpeechSnapshot()
        mainHandler.post {
            closePipeInternal()
            destroyRecognizerInternal()
        }
    }

    private fun isOnDeviceAvailable(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    private fun hasAlternateEngine(): Boolean =
        isOnDeviceAvailable() && SpeechRecognizer.isRecognitionAvailable(context)

    private fun canUsePcmPipeMode(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            AndroidLivePcmBus.isRecordingPcmActive

    private fun engineLabel(): String {
        val base = if (useOnDeviceOnly) "Android 온디바이스 STT" else "Android 기본 STT"
        return if (isPipeModeActive) "$base (라이브 스트리밍)" else base
    }

    private fun toLocaleTag(code: String): String = when (code) {
        "ko" -> "ko-KR"
        "en" -> "en-US"
        "ja" -> "ja-JP"
        "zh-Hant" -> "zh-TW"
        "zh-Hans" -> "zh-CN"
        "mn" -> "mn-MN"
        else -> "ko-KR"
    }

    private fun commitPendingPartial() {
        val pending = _state.value.partialText.trim()
        if (pending.isEmpty()) return
        appendCommittedPhrase(pending)
    }

    private fun appendCommittedPhrase(phrase: String) {
        val clean = phrase.trim()
        if (clean.isEmpty()) {
            _state.value = _state.value.copy(partialText = "", isSpeechDetected = false)
            return
        }
        val nowMs = SystemClock.elapsedRealtime()
        if (clean == lastCommittedPhraseText &&
            (nowMs - lastCommittedPhraseAtMs) in 0L..LiveTranscriptAggregator.DUPLICATE_WINDOW_MS
        ) {
            _state.value = _state.value.copy(partialText = "", isSpeechDetected = false)
            return
        }
        lastCommittedPhraseText = clean
        lastCommittedPhraseAtMs = nowMs
        committedPhraseSeq += 1L
        val combined = listOf(_state.value.committedText.trim(), clean)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        _state.value = _state.value.copy(
            committedText = combined,
            partialText = "",
            isSpeechDetected = false,
            errorMessage = null,
            lastCommittedPhrase = clean,
            lastCommittedPhraseSeq = committedPhraseSeq,
        )
    }

    private fun beginListeningInternal(recreateRecognizer: Boolean) {
        if (!shouldListen) return
        val mySessionId = ++activeSessionId
        mainHandler.removeCallbacks(pipeHealthWatchdog)
        closePipeInternal()

        val pipeMode = canUsePcmPipeMode()
        isPipeModeActive = pipeMode
        lastRecognitionActivityAtMs = SystemClock.elapsedRealtime()

        if (recreateRecognizer || recognizer == null) {
            destroyRecognizerInternal()
        }

        try {
            val sr = recognizer ?: run {
                val created = if (useOnDeviceOnly && isOnDeviceAvailable()) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } else {
                    useOnDeviceOnly = false
                    SpeechRecognizer.createSpeechRecognizer(context)
                }
                recognizer = created
                created
            }

            sr.setRecognitionListener(createListener(mySessionId))
            _state.value = _state.value.copy(engineName = engineLabel())

            val intent = if (pipeMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val readFd = openPipeAndStartWriter(mySessionId)
                if (readFd == null) {
                    isPipeModeActive = false
                    buildStandaloneMicIntent()
                } else {
                    buildPcmPipeIntent(readFd)
                }
            } else {
                buildStandaloneMicIntent()
            }

            if (isPipeModeActive) {
                mainHandler.postDelayed(pipeHealthWatchdog, PIPE_SILENCE_WATCHDOG_MS)
            }
            sr.startListening(intent)
        } catch (_: Throwable) {
            closePipeInternal()
            if (useOnDeviceOnly && SpeechRecognizer.isRecognitionAvailable(context)) {
                useOnDeviceOnly = false
                scheduleRestart(recreateRecognizer = true, delayMs = FALLBACK_RESTART_DELAY_MS)
            } else {
                shouldListen = false
                commitPendingPartial()
                _state.value = _state.value.copy(
                    status = LiveSpeechStatus.ERROR,
                    isSpeechDetected = false,
                    errorMessage = "실시간 음성 인식을 시작하지 못했어요. 전사 원문에 직접 입력할 수 있습니다.",
                )
            }
        }
    }

    private fun buildPcmPipeIntent(readFd: ParcelFileDescriptor): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, toLocaleTag(activeLanguageCode))
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, useOnDeviceOnly)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readFd)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, AndroidLivePcmBus.PCM_SAMPLE_RATE)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, AndroidLivePcmBus.PCM_CHANNEL_COUNT)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE)
            }
        }

    private fun buildStandaloneMicIntent(): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, toLocaleTag(activeLanguageCode))
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, useOnDeviceOnly)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && useSegmentedSessionForMic) {
                putExtra(
                    RecognizerIntent.EXTRA_SEGMENTED_SESSION,
                    RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                )
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5_000L)
            } else {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2_500L)
            }
        }

    private fun openPipeAndStartWriter(mySessionId: Long): ParcelFileDescriptor? {
        return try {
            val pipe = ParcelFileDescriptor.createPipe()
            val readFd = pipe[0]
            val writeFd = pipe[1]
            pipeReadFd = readFd
            pipeWriteFd = writeFd

            val queue = ArrayBlockingQueue<ByteArray>(PIPE_QUEUE_CAPACITY)
            val running = AtomicBoolean(true)
            pipeWriterRunning = running

            AndroidLivePcmBus.setConsumer { bytes, _ ->
                if (!running.get()) return@setConsumer
                if (!queue.offer(bytes)) {
                    queue.poll()
                    queue.offer(bytes)
                }
            }

            val writer = Thread({
                var outStream: FileOutputStream? = null
                try {
                    outStream = FileOutputStream(writeFd.fileDescriptor)
                    while (running.get()) {
                        val chunk = queue.poll(200L, TimeUnit.MILLISECONDS) ?: continue
                        outStream.write(chunk)
                    }
                } catch (_: IOException) {
                    // 인식기가 파이프 읽기 측을 닫은 경우 백그라운드/탭 전환 중에도 자동 복구 예약
                    if (shouldListen &&
                        mySessionId == activeSessionId &&
                        !AndroidLivePcmBus.isRecordingPaused &&
                        AndroidLivePcmBus.isRecordingPcmActive
                    ) {
                        mainHandler.postDelayed({
                            if (shouldListen &&
                                mySessionId == activeSessionId &&
                                !AndroidLivePcmBus.isRecordingPaused &&
                                AndroidLivePcmBus.isRecordingPcmActive
                            ) {
                                commitPendingPartial()
                                scheduleRestart(recreateRecognizer = true, delayMs = RESULT_RESTART_DELAY_MS)
                            }
                        }, RESULT_RESTART_DELAY_MS)
                    }
                } catch (_: InterruptedException) {
                    // 안전한 인터럽트 종료
                } finally {
                    running.set(false)
                    try {
                        outStream?.close()
                    } catch (_: Throwable) {
                        // Safe teardown
                    }
                }
            }, "HandadeulSttPipeWriter")
            pipeWriterThread = writer
            writer.start()
            readFd
        } catch (_: Throwable) {
            closePipeInternal()
            null
        }
    }

    private fun closePipeInternal() {
        AndroidLivePcmBus.setConsumer(null)
        pipeWriterRunning?.set(false)
        pipeWriterRunning = null
        try {
            pipeWriterThread?.interrupt()
        } catch (_: Throwable) {
            // Safe teardown
        }
        pipeWriterThread = null
        try {
            pipeWriteFd?.close()
        } catch (_: Throwable) {
            // Safe teardown
        }
        pipeWriteFd = null
        try {
            pipeReadFd?.close()
        } catch (_: Throwable) {
            // Safe teardown
        }
        pipeReadFd = null
    }

    private fun destroyRecognizerInternal() {
        val sr = recognizer ?: return
        recognizer = null
        try {
            sr.stopListening()
        } catch (_: Throwable) {
            // Safe teardown
        }
        try {
            sr.cancel()
        } catch (_: Throwable) {
            // Safe teardown
        }
        try {
            sr.destroy()
        } catch (_: Throwable) {
            // Safe teardown
        }
    }

    private fun scheduleRestart(recreateRecognizer: Boolean, delayMs: Long) {
        if (!shouldListen) return
        val expectedSession = activeSessionId
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            if (expectedSession != activeSessionId || !shouldListen) return@postDelayed
            beginListeningInternal(recreateRecognizer = recreateRecognizer)
        }, delayMs)
    }

    private fun createListener(mySessionId: Long): RecognitionListener = object : RecognitionListener {
        private fun isStale(): Boolean = mySessionId != activeSessionId || !shouldListen

        override fun onReadyForSpeech(params: Bundle?) = Unit

        override fun onBeginningOfSpeech() {
            if (isStale()) return
            lastRecognitionActivityAtMs = SystemClock.elapsedRealtime()
            consecutiveRecoverableErrors = 0
            _state.value = _state.value.copy(isSpeechDetected = true, errorMessage = null)
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (isStale()) return
            if (rmsdB > 2.5f && !_state.value.isSpeechDetected) {
                _state.value = _state.value.copy(isSpeechDetected = true)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        override fun onPartialResults(partialResults: Bundle?) {
            if (isStale()) return
            val stable = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            val unstable = partialResults?.getStringArrayList(EXTRA_UNSTABLE_TEXT)
                ?.firstOrNull()?.trim().orEmpty()
            val combined = LiveTranscriptAggregator.mergePartialSegments(stable, unstable)
            if (combined.isNotEmpty()) {
                receivedAnyRecognitionInSession = true
                lastRecognitionActivityAtMs = SystemClock.elapsedRealtime()
                consecutiveRecoverableErrors = 0
                _state.value = _state.value.copy(
                    partialText = combined,
                    isSpeechDetected = true,
                    errorMessage = null,
                )
            }
        }

        override fun onSegmentResults(segmentResults: Bundle) {
            if (isStale()) return
            val phrase = segmentResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            if (phrase.isNotEmpty()) {
                receivedAnyRecognitionInSession = true
                lastRecognitionActivityAtMs = SystemClock.elapsedRealtime()
                consecutiveRecoverableErrors = 0
                appendCommittedPhrase(phrase)
            }
        }

        override fun onEndOfSegmentedSession() {
            if (isStale()) return
            commitPendingPartial()
            closePipeInternal()
            scheduleRestart(recreateRecognizer = isPipeModeActive, delayMs = SEGMENT_RESTART_DELAY_MS)
        }

        override fun onResults(results: Bundle?) {
            if (isStale()) return
            val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            if (phrase.isNotEmpty()) {
                receivedAnyRecognitionInSession = true
                lastRecognitionActivityAtMs = SystemClock.elapsedRealtime()
                consecutiveRecoverableErrors = 0
            }
            appendCommittedPhrase(phrase)
            if (isPipeModeActive) {
                closePipeInternal()
            }
            // 파이프 모드에서는 매 세그먼트마다 새 SpeechRecognizer를 생성해 FD 스테일링 방지
            scheduleRestart(recreateRecognizer = isPipeModeActive, delayMs = RESULT_RESTART_DELAY_MS)
        }

        override fun onError(error: Int) {
            if (isStale()) return
            mainHandler.removeCallbacks(pipeHealthWatchdog)

            // API 33+ 마이크 세그먼트 모드를 거부하는 기기/엔진은 일반 마이크 모드로 즉시 폴백
            if (!isPipeModeActive &&
                useSegmentedSessionForMic &&
                !receivedAnyRecognitionInSession &&
                (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_SERVER)
            ) {
                useSegmentedSessionForMic = false
                commitPendingPartial()
                scheduleRestart(recreateRecognizer = true, delayMs = FALLBACK_RESTART_DELAY_MS)
                return
            }

            // 온디바이스 언어팩 미설치/실패 시 기기 기본 STT로 자동 폴백 (₩0 OS 내장)
            if (useOnDeviceOnly &&
                SpeechRecognizer.isRecognitionAvailable(context) &&
                (
                    error == ERROR_LANGUAGE_UNAVAILABLE_COMPAT ||
                        error == ERROR_LANGUAGE_NOT_SUPPORTED_COMPAT ||
                        error == SpeechRecognizer.ERROR_CLIENT ||
                        error == SpeechRecognizer.ERROR_SERVER ||
                        error == SpeechRecognizer.ERROR_NETWORK ||
                        error == ERROR_SERVER_DISCONNECTED_COMPAT
                    )
            ) {
                useOnDeviceOnly = false
                commitPendingPartial()
                _state.value = _state.value.copy(
                    engineName = engineLabel(),
                    isSpeechDetected = false,
                )
                scheduleRestart(recreateRecognizer = true, delayMs = FALLBACK_RESTART_DELAY_MS)
                return
            }

            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                -> {
                    commitPendingPartial()
                    _state.value = _state.value.copy(isSpeechDetected = false)
                    scheduleRestart(recreateRecognizer = isPipeModeActive, delayMs = RESTART_DELAY_MS)
                }

                SpeechRecognizer.ERROR_CLIENT,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                ERROR_TOO_MANY_REQUESTS_COMPAT,
                ERROR_SERVER_DISCONNECTED_COMPAT,
                SpeechRecognizer.ERROR_SERVER,
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                -> {
                    commitPendingPartial()
                    consecutiveRecoverableErrors += 1
                    val keepAlivePipe = isPipeModeActive &&
                        AndroidLivePcmBus.isRecordingPcmActive &&
                        !AndroidLivePcmBus.isRecordingPaused
                    if (keepAlivePipe || consecutiveRecoverableErrors <= MAX_RECOVERABLE_RETRIES) {
                        val backoffMs = minOf(
                            MAX_RECOVERABLE_BACKOFF_MS,
                            RECOVERABLE_BASE_BACKOFF_MS * consecutiveRecoverableErrors,
                        )
                        _state.value = _state.value.copy(isSpeechDetected = false)
                        scheduleRestart(recreateRecognizer = true, delayMs = backoffMs)
                    } else {
                        shouldListen = false
                        closePipeInternal()
                        _state.value = _state.value.copy(
                            status = LiveSpeechStatus.ERROR,
                            isSpeechDetected = false,
                            errorMessage = "음성 인식이 일시 중단됐어요. 지금까지 인식된 내용은 유지됩니다.",
                        )
                    }
                }

                SpeechRecognizer.ERROR_AUDIO -> {
                    commitPendingPartial()
                    val keepAlivePipe = isPipeModeActive &&
                        AndroidLivePcmBus.isRecordingPcmActive &&
                        !AndroidLivePcmBus.isRecordingPaused
                    if (keepAlivePipe) {
                        if (!triedEngineSwitchInPipeMode && hasAlternateEngine()) {
                            triedEngineSwitchInPipeMode = true
                            useOnDeviceOnly = !useOnDeviceOnly
                        }
                        consecutiveRecoverableErrors += 1
                        val backoffMs = minOf(
                            MAX_RECOVERABLE_BACKOFF_MS,
                            RECOVERABLE_BASE_BACKOFF_MS * consecutiveRecoverableErrors,
                        )
                        _state.value = _state.value.copy(
                            engineName = engineLabel(),
                            isSpeechDetected = false,
                        )
                        scheduleRestart(recreateRecognizer = true, delayMs = backoffMs)
                    } else {
                        shouldListen = false
                        closePipeInternal()
                        _state.value = _state.value.copy(
                            status = LiveSpeechStatus.ERROR,
                            isSpeechDetected = false,
                            errorMessage = "다른 마이크 작업과 겹쳐 실시간 받아쓰기를 멈췄어요. 녹음은 계속 진행됩니다.",
                        )
                    }
                }

                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    shouldListen = false
                    commitPendingPartial()
                    closePipeInternal()
                    _state.value = _state.value.copy(
                        status = LiveSpeechStatus.ERROR,
                        isSpeechDetected = false,
                        errorMessage = "마이크 권한이 필요합니다.",
                    )
                }

                else -> {
                    commitPendingPartial()
                    val keepAlivePipe = isPipeModeActive &&
                        AndroidLivePcmBus.isRecordingPcmActive &&
                        !AndroidLivePcmBus.isRecordingPaused
                    if (keepAlivePipe) {
                        consecutiveRecoverableErrors += 1
                        val backoffMs = minOf(
                            MAX_RECOVERABLE_BACKOFF_MS,
                            RECOVERABLE_BASE_BACKOFF_MS * consecutiveRecoverableErrors,
                        )
                        _state.value = _state.value.copy(isSpeechDetected = false)
                        scheduleRestart(recreateRecognizer = true, delayMs = backoffMs)
                    } else {
                        shouldListen = false
                        closePipeInternal()
                        _state.value = _state.value.copy(
                            status = LiveSpeechStatus.ERROR,
                            isSpeechDetected = false,
                            errorMessage = "음성 인식이 일시 중단됐어요. 전사 원문에 직접 입력할 수 있습니다.",
                        )
                    }
                }
            }
        }
    }
}

class AndroidOfflineTranscriber(
    private val context: Context,
) : SermonOfflineTranscriber {
    override fun inspectLocalModel(): OfflineSttModelInfo {
        val dir = File(context.filesDir, "models")
        val modelFile = dir.listFiles()?.firstOrNull { file ->
            file.isFile && (file.name.endsWith(".onnx", ignoreCase = true) ||
                file.name.endsWith(".bin", ignoreCase = true))
        }
        return if (modelFile != null) {
            val engine = if (modelFile.name.endsWith(".onnx", ignoreCase = true)) {
                "Sherpa-ONNX (${modelFile.name})"
            } else {
                "whisper.cpp (${modelFile.name})"
            }
            OfflineSttModelInfo(
                engineName = engine,
                status = OfflineModelStatus.READY,
                modelPath = modelFile.absolutePath,
            )
        } else {
            OfflineSttModelInfo(
                engineName = "Sherpa-ONNX / whisper.cpp 슬롯",
                status = OfflineModelStatus.NOT_INSTALLED,
            )
        }
    }
}

actual fun createPlatformSermonSpeechEngine(): SermonLiveSpeechEngine {
    val ctx = HandadeulAndroidContext.getOrNull() ?: return SimulatedSermonSpeechEngine()
    return AndroidSermonLiveSpeechEngine(ctx)
}

actual fun createPlatformOfflineTranscriber(): SermonOfflineTranscriber {
    val ctx = HandadeulAndroidContext.getOrNull()
        ?: return object : SermonOfflineTranscriber {
            override fun inspectLocalModel(): OfflineSttModelInfo = OfflineSttModelInfo(
                engineName = "Sherpa-ONNX / whisper.cpp 슬롯",
                status = OfflineModelStatus.NOT_INSTALLED,
            )
        }
    return AndroidOfflineTranscriber(ctx)
}
