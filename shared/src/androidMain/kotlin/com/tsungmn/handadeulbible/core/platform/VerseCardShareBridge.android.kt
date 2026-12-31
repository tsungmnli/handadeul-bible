package com.tsungmn.handadeulbible.core.platform

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import com.tsungmn.handadeulbible.core.database.HandadeulAndroidContext
import java.io.File
import java.io.FileOutputStream

private const val KAKAOTALK_PACKAGE = "com.kakao.talk"
private const val MIN_SHARE_SHORT_SIDE_PX = 1080

private class AndroidVerseCardShareHandler : VerseCardShareHandler {

    override fun isKakaoTalkAvailable(): Boolean {
        val ctx = HandadeulAndroidContext.getOrNull() ?: return false
        return runCatching {
            ctx.packageManager.getLaunchIntentForPackage(KAKAOTALK_PACKAGE) != null
        }.getOrDefault(false)
    }

    override fun sharePng(image: ImageBitmap, fileName: String, title: String): VerseCardActionResult {
        val ctx = HandadeulAndroidContext.getOrNull()
            ?: return VerseCardActionResult(false, "공유할 앱 컨텍스트를 찾을 수 없어요.")
        return runCatching {
            val uri = writeShareCachePng(ctx, image, fileName)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                clipData = ClipData.newRawUri(title, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(chooser)
            VerseCardActionResult(true, "말씀 카드를 공유했어요.")
        }.getOrElse { err ->
            VerseCardActionResult(
                success = false,
                message = err.message?.takeIf { it.isNotBlank() } ?: "이미지 공유에 실패했어요.",
            )
        }
    }

    override fun sharePngToKakaoTalk(image: ImageBitmap, fileName: String, title: String): VerseCardActionResult {
        val ctx = HandadeulAndroidContext.getOrNull()
            ?: return VerseCardActionResult(false, "공유할 앱 컨텍스트를 찾을 수 없어요.")
        return runCatching {
            val uri = writeShareCachePng(ctx, image, fileName)
            val kakaoIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                setPackage(KAKAOTALK_PACKAGE)
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                clipData = ClipData.newRawUri(title, uri)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(kakaoIntent)
            VerseCardActionResult(true, "카카오톡으로 말씀 카드를 공유했어요.")
        }.getOrElse { err ->
            if (err is ActivityNotFoundException) {
                sharePng(image, fileName, title)
            } else {
                sharePng(image, fileName, title)
            }
        }
    }

    override fun savePngToGallery(image: ImageBitmap, fileName: String): VerseCardActionResult {
        val ctx = HandadeulAndroidContext.getOrNull()
            ?: return VerseCardActionResult(false, "저장소를 찾을 수 없어요.")
        return runCatching {
            val safeName = "${sanitizeFileName(fileName)}_${System.currentTimeMillis()}.png"
            val (bitmap, shouldRecycle) = ensureMinShareResolution(image.asAndroidBitmap())
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = ctx.contentResolver
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/HandadeulBible",
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("갤러리 항목을 만들지 못했어요.")
                    try {
                        resolver.openOutputStream(uri)?.use { stream ->
                            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                                "이미지 저장에 실패했어요."
                            }
                        } ?: error("갤러리 스트림을 열지 못했어요.")
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    } catch (e: Throwable) {
                        resolver.delete(uri, null, null)
                        throw e
                    }
                } else {
                    val dir = ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: ctx.filesDir
                    val target = File(dir, safeName)
                    FileOutputStream(target).use { stream ->
                        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                            "이미지 저장에 실패했어요."
                        }
                    }
                }
            } finally {
                if (shouldRecycle) {
                    bitmap.recycle()
                }
            }

            VerseCardActionResult(true, "갤러리에 말씀 카드를 저장했어요.")
        }.getOrElse { err ->
            VerseCardActionResult(
                success = false,
                message = err.message?.takeIf { it.isNotBlank() } ?: "이미지 저장에 실패했어요.",
            )
        }
    }

    private fun writeShareCachePng(ctx: Context, image: ImageBitmap, fileName: String): Uri {
        val safeName = sanitizeFileName(fileName)
        val cacheDir = File(ctx.cacheDir, "shared_cards").apply { mkdirs() }
        val outFile = File(cacheDir, "$safeName.png")
        val (bitmap, shouldRecycle) = ensureMinShareResolution(image.asAndroidBitmap())
        try {
            FileOutputStream(outFile).use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    "이미지 변환에 실패했어요."
                }
            }
        } finally {
            if (shouldRecycle) {
                bitmap.recycle()
            }
        }
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", outFile)
    }

    /**
     * 카카오톡 이미지 재압축 시 글씨가 흐려지지 않도록 짧은 변 기준 최소 1080px 보장
     */
    private fun ensureMinShareResolution(
        src: Bitmap,
        minShortSidePx: Int = MIN_SHARE_SHORT_SIDE_PX,
    ): Pair<Bitmap, Boolean> {
        val shortSide = minOf(src.width, src.height)
        if (shortSide <= 0 || shortSide >= minShortSidePx) {
            return src to false
        }
        val scale = minShortSidePx.toFloat() / shortSide.toFloat()
        val targetW = (src.width * scale).toInt().coerceAtLeast(1)
        val targetH = (src.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, targetW, targetH, true)
        return scaled to (scaled !== src)
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "handadeul_verse_card" }
}

actual fun createPlatformVerseCardShareHandler(): VerseCardShareHandler = AndroidVerseCardShareHandler()
