package com.tsungmn.handadeulbible.core.network

enum class NetworkConnectionType {
    WIFI,
    CELLULAR,
    OFFLINE,
    UNKNOWN,
}

interface PlatformPackFetcher {
    fun currentNetworkType(): NetworkConnectionType
    suspend fun fetchText(url: String): Result<String>
}

expect fun createPlatformPackFetcher(): PlatformPackFetcher
