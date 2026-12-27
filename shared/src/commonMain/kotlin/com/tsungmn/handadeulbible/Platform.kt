package com.tsungmn.handadeulbible

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
