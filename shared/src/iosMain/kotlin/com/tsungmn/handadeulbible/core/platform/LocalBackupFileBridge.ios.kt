package com.tsungmn.handadeulbible.core.platform

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

@OptIn(ExperimentalForeignApi::class)
private class IosLocalBackupFileHandler : LocalBackupFileHandler {
    private fun backupsPath(): String? {
        val fm = NSFileManager.defaultManager
        val docs = fm.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).firstOrNull() as? platform.Foundation.NSURL
            ?: return null
        val path = docs.path?.let { "$it/backups" } ?: return null
        if (!fm.fileExistsAtPath(path)) {
            fm.createDirectoryAtPath(path, withIntermediateDirectories = true, attributes = null, error = null)
        }
        return path
    }

    override fun saveTextFile(fileName: String, content: String, mimeType: String): LocalBackupFileResult {
        val dir = backupsPath()
            ?: return LocalBackupFileResult(success = false, message = "문서 저장소를 찾을 수 없습니다.")
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetPath = "$dir/$safeName"
        @Suppress("CAST_NEVER_SUCCEEDS")
        val nsText = content as NSString
        val ok = nsText.writeToFile(targetPath, atomically = true, encoding = NSUTF8StringEncoding, error = null)
        return if (ok) {
            LocalBackupFileResult(
                success = true,
                fileName = safeName,
                filePath = targetPath,
                message = "백업 파일을 저장했어요: $safeName",
            )
        } else {
            LocalBackupFileResult(success = false, message = "파일 저장 중 오류가 발생했어요.")
        }
    }

    override fun listBackupFiles(): List<String> {
        val dir = backupsPath() ?: return emptyList()
        val items = NSFileManager.defaultManager.contentsOfDirectoryAtPath(dir, error = null) ?: return emptyList()
        return items.filterIsInstance<String>()
            .filter { it.endsWith(".json", ignoreCase = true) }
            .sortedDescending()
    }

    override fun readBackupFile(fileName: String): Result<String> = runCatching {
        val dir = backupsPath() ?: error("문서 저장소를 찾을 수 없습니다.")
        val safeName = fileName.substringAfterLast('/')
        val targetPath = "$dir/$safeName"
        NSString.stringWithContentsOfFile(targetPath, encoding = NSUTF8StringEncoding, error = null)
            ?: error("백업 파일을 읽을 수 없습니다.")
    }

    override fun shareTextContent(title: String, content: String, mimeType: String): Boolean {
        val rootVc = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return false
        val activity = UIActivityViewController(activityItems = listOf(content), applicationActivities = null)
        rootVc.presentViewController(activity, animated = true, completion = null)
        return true
    }
}

actual fun createPlatformBackupFileHandler(): LocalBackupFileHandler = IosLocalBackupFileHandler()
