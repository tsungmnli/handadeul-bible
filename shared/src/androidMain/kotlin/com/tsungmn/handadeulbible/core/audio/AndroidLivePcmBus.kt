package com.tsungmn.handadeulbible.core.audio

import android.os.SystemClock

/**
 * 단일 마이크(AudioRecord)에서 캡처한 16kHz Mono PCM16 프레임을
 * 인코더(MediaCodec AAC)와 실시간 STT(SpeechRecognizer EXTRA_AUDIO_SOURCE 파이프)로
 * 안전하게 분배(tee)하기 위한 내부 버스.
 */
internal object AndroidLivePcmBus {
    const val PCM_SAMPLE_RATE = 16_000
    const val PCM_CHANNEL_COUNT = 1

    @Volatile
    var isRecordingPcmActive: Boolean = false

    @Volatile
    var isRecordingPaused: Boolean = false

    @Volatile
    var lastVoiceDetectedAtMs: Long = 0L

    @Volatile
    private var pcmConsumer: ((ByteArray, Int) -> Unit)? = null

    fun setConsumer(consumer: ((ByteArray, Int) -> Unit)?) {
        pcmConsumer = consumer
    }

    fun dispatchPcm(buffer: ByteArray, length: Int, hasVoice: Boolean) {
        if (hasVoice) {
            lastVoiceDetectedAtMs = SystemClock.elapsedRealtime()
        }
        val consumer = pcmConsumer ?: return
        try {
            consumer.invoke(buffer, length)
        } catch (_: Throwable) {
            // STT 소비자 오류가 녹음 파이프라인을 중단시키지 않도록 보호
        }
    }

    fun reset() {
        isRecordingPcmActive = false
        isRecordingPaused = false
        lastVoiceDetectedAtMs = 0L
    }
}
