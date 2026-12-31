package com.tsungmn.handadeulbible.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.tsungmn.handadeulbible.db.content.ContentDatabase
import com.tsungmn.handadeulbible.db.user.UserDatabase
import java.io.File

/**
 * Android 앱 컨텍스트 보관기 (MainActivity.onCreate에서 1회 초기화)
 */
object HandadeulAndroidContext {
    private var applicationContext: Context? = null

    fun init(context: Context) {
        applicationContext = context.applicationContext
    }

    internal fun getOrNull(): Context? = applicationContext
}

class AndroidDatabaseDriverFactory(
    private val context: Context,
) : DatabaseDriverFactory {
    override fun createContentDriver(): SqlDriver {
        ensureBundledContentDatabaseInstalled(context)
        return AndroidSqliteDriver(
            schema = ContentDatabase.Schema,
            context = context,
            name = CONTENT_DB_NAME,
        )
    }

    override fun createUserDriver(): SqlDriver = AndroidSqliteDriver(
        schema = UserDatabase.Schema,
        context = context,
        name = USER_DB_NAME,
    )
}

/**
 * APK assets/handadeul_content.db가 번들되어 있을 때 최초 실행 또는 버전 변경 시
 * 내부 데이터베이스 경로로 안전하게 복사합니다 (없으면 SampleContentSeeder로 자동 폴백).
 */
private fun ensureBundledContentDatabaseInstalled(context: Context) {
    val hasBundledAsset = runCatching {
        context.assets.open(CONTENT_DB_NAME).use { true }
    }.getOrDefault(false)
    if (!hasBundledAsset) return

    val assetVersion = runCatching {
        context.assets.open(CONTENT_DB_VERSION_FILE).bufferedReader().use { it.readText().trim() }
    }.getOrNull()?.takeIf { it.isNotEmpty() } ?: "1"

    val prefs = context.getSharedPreferences(CONTENT_DB_PREFS_NAME, Context.MODE_PRIVATE)
    val installedVersion = prefs.getString(PREF_INSTALLED_CONTENT_VERSION, null)
    val dbFile = context.getDatabasePath(CONTENT_DB_NAME)

    if (dbFile.exists() && installedVersion == assetVersion) return

    runCatching {
        dbFile.parentFile?.mkdirs()
        // WAL/SHM/Journal 잔존 파일 제거
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            val sidecar = File(dbFile.parentFile, "$CONTENT_DB_NAME$suffix")
            if (sidecar.exists()) sidecar.delete()
        }

        val tempFile = File(dbFile.parentFile, "$CONTENT_DB_NAME.tmp")
        context.assets.open(CONTENT_DB_NAME).use { input ->
            tempFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        if (dbFile.exists()) {
            dbFile.delete()
        }
        check(tempFile.renameTo(dbFile)) { "Failed to move bundled content DB into place." }
        prefs.edit().putString(PREF_INSTALLED_CONTENT_VERSION, assetVersion).apply()
    }.onFailure {
        // Fallback to SampleContentSeeder if bundled DB installation fails.
    }
}

actual fun createPlatformDatabaseDriverFactory(): DatabaseDriverFactory? {
    val context = HandadeulAndroidContext.getOrNull() ?: return null
    return AndroidDatabaseDriverFactory(context)
}

internal const val CONTENT_DB_NAME = "handadeul_content.db"
internal const val CONTENT_DB_VERSION_FILE = "handadeul_content_version.txt"
internal const val USER_DB_NAME = "handadeul_user.db"
private const val CONTENT_DB_PREFS_NAME = "handadeul_content_db_prefs"
private const val PREF_INSTALLED_CONTENT_VERSION = "installed_content_version"
