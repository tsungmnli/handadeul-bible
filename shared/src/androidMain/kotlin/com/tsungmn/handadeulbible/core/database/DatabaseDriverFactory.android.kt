package com.tsungmn.handadeulbible.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.tsungmn.handadeulbible.db.content.ContentDatabase
import com.tsungmn.handadeulbible.db.user.UserDatabase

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
    override fun createContentDriver(): SqlDriver = AndroidSqliteDriver(
        schema = ContentDatabase.Schema,
        context = context,
        name = CONTENT_DB_NAME,
    )

    override fun createUserDriver(): SqlDriver = AndroidSqliteDriver(
        schema = UserDatabase.Schema,
        context = context,
        name = USER_DB_NAME,
    )
}

actual fun createPlatformDatabaseDriverFactory(): DatabaseDriverFactory? {
    val context = HandadeulAndroidContext.getOrNull() ?: return null
    return AndroidDatabaseDriverFactory(context)
}

internal const val CONTENT_DB_NAME = "handadeul_content.db"
internal const val USER_DB_NAME = "handadeul_user.db"
