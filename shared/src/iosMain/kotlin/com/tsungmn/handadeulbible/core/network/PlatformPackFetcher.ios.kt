package com.tsungmn.handadeulbible.core.network

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithURL
import kotlin.coroutines.resume

class IosPlatformPackFetcher : PlatformPackFetcher {
    override fun currentNetworkType(): NetworkConnectionType = NetworkConnectionType.UNKNOWN

    @OptIn(ExperimentalForeignApi::class)
    override suspend fun fetchText(url: String): Result<String> = suspendCancellableCoroutine { cont ->
        val nsUrl = NSURL.URLWithString(url)
        if (nsUrl == null) {
            cont.resume(Result.failure(IllegalArgumentException("Invalid URL: $url")))
            return@suspendCancellableCoroutine
        }
        val task = NSURLSession.sharedSession.dataTaskWithURL(nsUrl) { data, response, error ->
            if (!cont.isActive) return@dataTaskWithURL
            if (error != null) {
                cont.resume(Result.failure(RuntimeException(error.localizedDescription)))
                return@dataTaskWithURL
            }
            val http = response as? NSHTTPURLResponse
            if (http != null && http.statusCode !in 200L..299L) {
                cont.resume(Result.failure(RuntimeException("HTTP ${http.statusCode} while downloading pack.")))
                return@dataTaskWithURL
            }
            val text = data?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString() }
            if (text == null) {
                cont.resume(Result.failure(RuntimeException("Empty or invalid UTF-8 response.")))
            } else {
                cont.resume(Result.success(text))
            }
        }
        cont.invokeOnCancellation { task.cancel() }
        task.resume()
    }
}

actual fun createPlatformPackFetcher(): PlatformPackFetcher = IosPlatformPackFetcher()
