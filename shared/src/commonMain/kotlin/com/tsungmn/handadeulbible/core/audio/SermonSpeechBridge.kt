package com.tsungmn.handadeulbible.core.audio

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LiveSpeechStatus {
    IDLE,
    LISTENING,
    PAUSED,
    UNAVAILABLE,
    ERROR,
}

@Immutable
data class LiveSpeechSnapshot(
    val status: LiveSpeechStatus = LiveSpeechStatus.IDLE,
    val languageCode: String = "ko",
    val committedText: String = "",
    val partialText: String = "",
    val engineName: String = "온디바이스 STT",
    val isSpeechDetected: Boolean = false,
    val errorMessage: String? = null,
    val lastCommittedPhrase: String = "",
    val lastCommittedPhraseSeq: Long = 0L,
) {
    val fullText: String
        get() = listOf(committedText.trim(), partialText.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
}

/**
 * ₩0 온디바이스 실시간 음성 받아쓰기(STT) 브리지 인터페이스
 * - Android: SpeechRecognizer(On-Device 우선, 오프라인 선호)
 * - 향후 Sherpa-ONNX Streaming Zipformer 모델 드롭인 교체 가능
 */
interface SermonLiveSpeechEngine {
    val state: StateFlow<LiveSpeechSnapshot>
    fun isAvailable(): Boolean
    fun start(languageCode: String, startDelayMs: Long = 0L): Boolean
    fun pause()
    fun resume()
    fun stop(): String
    fun cancel()
}

enum class OfflineModelStatus {
    NOT_INSTALLED,
    READY,
}

@Immutable
data class OfflineSttModelInfo(
    val engineName: String,
    val status: OfflineModelStatus,
    val modelPath: String? = null,
)

/**
 * 녹음 후 오프라인 다국어 STT(whisper.cpp / Sherpa-ONNX) 로컬 모델 슬롯 인터페이스
 */
interface SermonOfflineTranscriber {
    fun inspectLocalModel(): OfflineSttModelInfo
}

class SimulatedSermonSpeechEngine : SermonLiveSpeechEngine {
    private val _state = MutableStateFlow(LiveSpeechSnapshot())
    override val state: StateFlow<LiveSpeechSnapshot> = _state.asStateFlow()

    override fun isAvailable(): Boolean = true

    override fun start(languageCode: String, startDelayMs: Long): Boolean {
        _state.value = LiveSpeechSnapshot(
            status = LiveSpeechStatus.LISTENING,
            languageCode = languageCode,
            committedText = "",
            partialText = "실시간 받아쓰기를 준비했어요.",
            engineName = "시뮬레이션 온디바이스 STT",
            isSpeechDetected = false,
        )
        return true
    }

    override fun pause() {
        if (_state.value.status == LiveSpeechStatus.LISTENING) {
            _state.value = _state.value.copy(status = LiveSpeechStatus.PAUSED)
        }
    }

    override fun resume() {
        if (_state.value.status == LiveSpeechStatus.PAUSED) {
            _state.value = _state.value.copy(status = LiveSpeechStatus.LISTENING)
        }
    }

    override fun stop(): String {
        val text = _state.value.fullText
        _state.value = LiveSpeechSnapshot(languageCode = _state.value.languageCode)
        return text
    }

    override fun cancel() {
        _state.value = LiveSpeechSnapshot()
    }
}

expect fun createPlatformSermonSpeechEngine(): SermonLiveSpeechEngine

expect fun createPlatformOfflineTranscriber(): SermonOfflineTranscriber
