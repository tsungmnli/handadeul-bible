package com.tsungmn.handadeulbible.core.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageWriteToSavedPhotosAlbum

@OptIn(ExperimentalForeignApi::class)
private class IosVerseCardShareHandler : VerseCardShareHandler {

    private fun encodeToUiImage(image: ImageBitmap): UIImage? {
        val skiaImage = Image.makeFromBitmap(image.asSkiaBitmap())
        val bytes = skiaImage.encodeToData(EncodedImageFormat.PNG)?.bytes ?: return null
        val nsData: NSData = bytes.usePinned { pinned ->
            NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong())
        }
        return UIImage(data = nsData)
    }

    override fun sharePng(image: ImageBitmap, fileName: String, title: String): VerseCardActionResult {
        val uiImage = encodeToUiImage(image)
            ?: return VerseCardActionResult(false, "이미지 변환에 실패했어요.")
        val rootVc = UIApplication.sharedApplication.keyWindow?.rootViewController
            ?: return VerseCardActionResult(false, "공유 시트를 열 수 없어요.")
        val activity = UIActivityViewController(
            activityItems = listOf(uiImage),
            applicationActivities = null,
        )
        rootVc.presentViewController(activity, animated = true, completion = null)
        return VerseCardActionResult(true, "말씀 카드를 공유했어요.")
    }

    override fun savePngToGallery(image: ImageBitmap, fileName: String): VerseCardActionResult {
        val uiImage = encodeToUiImage(image)
            ?: return VerseCardActionResult(false, "이미지 변환에 실패했어요.")
        UIImageWriteToSavedPhotosAlbum(uiImage, null, null, null)
        return VerseCardActionResult(true, "사진첩에 말씀 카드를 저장했어요.")
    }
}

actual fun createPlatformVerseCardShareHandler(): VerseCardShareHandler = IosVerseCardShareHandler()
