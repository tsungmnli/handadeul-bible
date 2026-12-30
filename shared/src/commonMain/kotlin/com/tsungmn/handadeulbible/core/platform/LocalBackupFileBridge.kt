package com.tsungmn.handadeulbible.core.platform

data class LocalBackupFileResult(
    val success: Boolean,
    val fileName: String? = null,
    val filePath: String? = null,
    val message: String,
)

interface LocalBackupFileHandler {
    fun saveTextFile(fileName: String, content: String, mimeType: String): LocalBackupFileResult
    fun listBackupFiles(): List<String>
    fun readBackupFile(fileName: String): Result<String>
    fun shareTextContent(title: String, content: String, mimeType: String = "text/plain"): Boolean
}

expect fun createPlatformBackupFileHandler(): LocalBackupFileHandler
