package com.tsungmn.handadeulbible.core.audio

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
private class IosOfflineTranscriber : SermonOfflineTranscriber {
    override fun inspectLocalModel(): OfflineSttModelInfo {
        val fm = NSFileManager.defaultManager
        val docs = fm.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).firstOrNull() as? NSURL
        val dir = docs?.path?.let { "$it/models" }
        val found = dir?.let { path ->
            fm.contentsOfDirectoryAtPath(path, error = null)
                ?.filterIsInstance<String>()
                ?.firstOrNull { name ->
                    name.endsWith(".onnx", ignoreCase = true) || name.endsWith(".bin", ignoreCase = true)
                }
        }
        return if (found != null && dir != null) {
            val engine = if (found.endsWith(".onnx", ignoreCase = true)) {
                "Sherpa-ONNX ($found)"
            } else {
                "whisper.cpp ($found)"
            }
            OfflineSttModelInfo(
                engineName = engine,
                status = OfflineModelStatus.READY,
                modelPath = "$dir/$found",
            )
        } else {
            OfflineSttModelInfo(
                engineName = "Sherpa-ONNX / whisper.cpp 슬롯",
                status = OfflineModelStatus.NOT_INSTALLED,
            )
        }
    }
}

actual fun createPlatformSermonSpeechEngine(): SermonLiveSpeechEngine = SimulatedSermonSpeechEngine()

actual fun createPlatformOfflineTranscriber(): SermonOfflineTranscriber = IosOfflineTranscriber()
