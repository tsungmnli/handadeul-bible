package com.tsungmn.handadeulbible.core.platform

import android.content.Intent
import com.tsungmn.handadeulbible.core.database.HandadeulAndroidContext
import java.io.File

private class AndroidLocalBackupFileHandler : LocalBackupFileHandler {
    private fun backupsDir(): File? {
        val ctx = HandadeulAndroidContext.getOrNull() ?: return null
        return File(ctx.filesDir, "backups").apply {
            if (!exists()) mkdirs()
        }
    }

    override fun saveTextFile(fileName: String, content: String, mimeType: String): LocalBackupFileResult {
        val dir = backupsDir()
            ?: return LocalBackupFileResult(
                success = false,
                message = "앱 저장소를 찾을 수 없습니다.",
            )
        return runCatching {
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val target = File(dir, safeName)
            target.writeText(content, Charsets.UTF_8)
            LocalBackupFileResult(
                success = true,
                fileName = safeName,
                filePath = target.absolutePath,
                message = "백업 파일을 저장했어요: $safeName",
            )
        }.getOrElse { err ->
            LocalBackupFileResult(
                success = false,
                message = err.message ?: "파일 저장 중 오류가 발생했어요.",
            )
        }
    }

    override fun listBackupFiles(): List<String> {
        val dir = backupsDir() ?: return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { it.name }
            .orEmpty()
    }

    override fun readBackupFile(fileName: String): Result<String> = runCatching {
        val dir = backupsDir() ?: error("앱 저장소를 찾을 수 없습니다.")
        val safeName = File(fileName).name
        val target = File(dir, safeName)
        require(target.exists() && target.isFile) { "백업 파일을 찾을 수 없습니다." }
        target.readText(Charsets.UTF_8)
    }

    override fun shareTextContent(title: String, content: String, mimeType: String): Boolean {
        val ctx = HandadeulAndroidContext.getOrNull() ?: return false
        return runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, content)
            }
            val chooser = Intent.createChooser(sendIntent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}

actual fun createPlatformBackupFileHandler(): LocalBackupFileHandler = AndroidLocalBackupFileHandler()
