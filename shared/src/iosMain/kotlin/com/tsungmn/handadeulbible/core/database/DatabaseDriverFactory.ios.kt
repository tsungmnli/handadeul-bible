package com.tsungmn.handadeulbible.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.tsungmn.handadeulbible.db.content.ContentDatabase
import com.tsungmn.handadeulbible.db.user.UserDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

class IosDatabaseDriverFactory : DatabaseDriverFactory {
    override fun createContentDriver(): SqlDriver {
        ensureBundledContentDatabaseInstalledIos()
        return NativeSqliteDriver(
            schema = ContentDatabase.Schema,
            name = CONTENT_DB_NAME,
        )
    }

    override fun createUserDriver(): SqlDriver = NativeSqliteDriver(
        schema = UserDatabase.Schema,
        name = USER_DB_NAME,
    )
}

/**
 * iOS 앱 번들에 handadeul_content.db가 포함되어 있으면 최초 실행 시
 * Application Support/databases 경로로 복사합니다 (없으면 SampleContentSeeder로 자동 폴백).
 */
@OptIn(ExperimentalForeignApi::class)
private fun ensureBundledContentDatabaseInstalledIos() {
    val bundledPath = NSBundle.mainBundle.pathForResource(
        name = "handadeul_content",
        ofType = "db",
    ) ?: return

    val fileManager = NSFileManager.defaultManager
    val appSupportDir = NSSearchPathForDirectoriesInDomains(
        NSApplicationSupportDirectory,
        NSUserDomainMask,
        true,
    ).firstOrNull() as? String ?: return

    val dbDir = "$appSupportDir/databases"
    val targetPath = "$dbDir/$CONTENT_DB_NAME"
    if (fileManager.fileExistsAtPath(targetPath)) return

    fileManager.createDirectoryAtPath(
        path = dbDir,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    fileManager.copyItemAtPath(
        srcPath = bundledPath,
        toPath = targetPath,
        error = null,
    )
}

actual fun createPlatformDatabaseDriverFactory(): DatabaseDriverFactory? = IosDatabaseDriverFactory()

internal const val CONTENT_DB_NAME = "handadeul_content.db"
internal const val USER_DB_NAME = "handadeul_user.db"
