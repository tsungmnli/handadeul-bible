package com.tsungmn.handadeulbible.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.tsungmn.handadeulbible.db.content.ContentDatabase
import com.tsungmn.handadeulbible.db.user.UserDatabase

class IosDatabaseDriverFactory : DatabaseDriverFactory {
    override fun createContentDriver(): SqlDriver = NativeSqliteDriver(
        schema = ContentDatabase.Schema,
        name = CONTENT_DB_NAME,
    )

    override fun createUserDriver(): SqlDriver = NativeSqliteDriver(
        schema = UserDatabase.Schema,
        name = USER_DB_NAME,
    )
}

actual fun createPlatformDatabaseDriverFactory(): DatabaseDriverFactory? = IosDatabaseDriverFactory()

internal const val CONTENT_DB_NAME = "handadeul_content.db"
internal const val USER_DB_NAME = "handadeul_user.db"
