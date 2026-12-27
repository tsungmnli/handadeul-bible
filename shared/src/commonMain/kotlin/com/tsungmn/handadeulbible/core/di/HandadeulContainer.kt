package com.tsungmn.handadeulbible.core.di

import com.tsungmn.handadeulbible.core.database.DatabaseDriverFactory
import com.tsungmn.handadeulbible.core.database.SampleContentSeeder
import com.tsungmn.handadeulbible.core.database.createPlatformDatabaseDriverFactory
import com.tsungmn.handadeulbible.data.repository.PreviewContentRepository
import com.tsungmn.handadeulbible.data.repository.PreviewUserRepository
import com.tsungmn.handadeulbible.data.repository.SqlDelightContentRepository
import com.tsungmn.handadeulbible.data.repository.SqlDelightUserRepository
import com.tsungmn.handadeulbible.db.content.ContentDatabase
import com.tsungmn.handadeulbible.db.user.UserDatabase
import com.tsungmn.handadeulbible.domain.repository.ContentRepository
import com.tsungmn.handadeulbible.domain.repository.UserRepository
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * 한다들성경 Koin DI 모듈 정의
 */
fun handadeulModule(driverFactory: DatabaseDriverFactory): Module = module {
    single {
        ContentDatabase(driverFactory.createContentDriver()).also { db ->
            SampleContentSeeder.seedIfNeeded(db)
        }
    }
    single {
        UserDatabase(driverFactory.createUserDriver())
    }
    single<ContentRepository> { SqlDelightContentRepository(get()) }
    single<UserRepository> { SqlDelightUserRepository(get()) }
}

/**
 * 런타임 저장소 번들 (Compose @Preview에서는 PreviewFallbackRepositories로 안전 폴백)
 */
data class HandadeulRepositories(
    val content: ContentRepository,
    val user: UserRepository,
)

object HandadeulContainer {
    private var cached: HandadeulRepositories? = null

    fun provideRepositories(): HandadeulRepositories {
        cached?.let { return it }
        val factory = createPlatformDatabaseDriverFactory()
            ?: return HandadeulRepositories(
                content = PreviewContentRepository(),
                user = PreviewUserRepository(),
            )
        val contentDb = ContentDatabase(factory.createContentDriver()).also {
            SampleContentSeeder.seedIfNeeded(it)
        }
        val userDb = UserDatabase(factory.createUserDriver())
        return HandadeulRepositories(
            content = SqlDelightContentRepository(contentDb),
            user = SqlDelightUserRepository(userDb),
        ).also { cached = it }
    }
}
