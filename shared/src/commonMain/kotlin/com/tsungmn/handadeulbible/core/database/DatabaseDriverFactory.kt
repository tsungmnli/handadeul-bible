package com.tsungmn.handadeulbible.core.database

import app.cash.sqldelight.db.SqlDriver

/**
 * Dual-DB 드라이버 팩토리
 * - Content DB: 읽기 전용 / 언어팩 교체 가능 (handadeul_content.db)
 * - User DB: 영구 사용자 기록 / JSON 백업 대상 (handadeul_user.db)
 */
interface DatabaseDriverFactory {
    fun createContentDriver(): SqlDriver
    fun createUserDriver(): SqlDriver
}

/**
 * 플랫폼 SQLite 드라이버 팩토리 생성
 * Compose @Preview 등 플랫폼 컨텍스트가 초기화되지 않은 환경에서는 null을 반환합니다.
 */
expect fun createPlatformDatabaseDriverFactory(): DatabaseDriverFactory?
