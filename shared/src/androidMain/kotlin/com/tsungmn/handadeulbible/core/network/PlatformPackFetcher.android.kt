package com.tsungmn.handadeulbible.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.tsungmn.handadeulbible.core.database.HandadeulAndroidContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class AndroidPlatformPackFetcher : PlatformPackFetcher {
    override fun currentNetworkType(): NetworkConnectionType {
        val context = HandadeulAndroidContext.getOrNull() ?: return NetworkConnectionType.UNKNOWN
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching NetworkConnectionType.UNKNOWN
            val active = cm.activeNetwork ?: return@runCatching NetworkConnectionType.OFFLINE
            val caps = cm.getNetworkCapabilities(active) ?: return@runCatching NetworkConnectionType.OFFLINE
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return@runCatching NetworkConnectionType.OFFLINE
            }
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkConnectionType.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkConnectionType.CELLULAR
                else -> NetworkConnectionType.UNKNOWN
            }
        }.getOrDefault(NetworkConnectionType.UNKNOWN)
    }

    override suspend fun fetchText(url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "HandadeulBible/1.0")
            }
            try {
                val code = connection.responseCode
                check(code in 200..299) { "HTTP $code while downloading pack." }
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }
}

actual fun createPlatformPackFetcher(): PlatformPackFetcher = AndroidPlatformPackFetcher()
