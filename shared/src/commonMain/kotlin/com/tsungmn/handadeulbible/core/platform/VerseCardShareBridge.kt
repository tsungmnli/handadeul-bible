package com.tsungmn.handadeulbible.core.platform

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class VerseCardActionResult(
    val success: Boolean,
    val message: String,
)

interface VerseCardShareHandler {
    fun sharePng(image: ImageBitmap, fileName: String, title: String): VerseCardActionResult
    fun savePngToGallery(image: ImageBitmap, fileName: String): VerseCardActionResult
    fun isKakaoTalkAvailable(): Boolean = false
    fun sharePngToKakaoTalk(image: ImageBitmap, fileName: String, title: String): VerseCardActionResult =
        sharePng(image, fileName, title)
}

expect fun createPlatformVerseCardShareHandler(): VerseCardShareHandler
