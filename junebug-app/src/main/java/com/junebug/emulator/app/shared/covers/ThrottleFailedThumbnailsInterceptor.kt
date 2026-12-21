package com.junebug.emulator.app.shared.covers

import android.os.SystemClock
import android.util.LruCache
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

object ThrottleFailedThumbnailsInterceptor : Interceptor {
    private data class Failure(val statusCode: Int, val retryAfterMillis: Long)

    private val failedThumbnailsStatusCode = LruCache<String, Failure>(256 * 1024)

    override fun intercept(chain: Interceptor.Chain): Response {
        val requestUrl = chain.request().url.toString()
        val now = SystemClock.elapsedRealtime()
        val previousFailure = failedThumbnailsStatusCode[requestUrl]
        if (previousFailure != null && previousFailure.retryAfterMillis > now) {
            throw IOException("Thumbnail previously failed with code: ${previousFailure.statusCode}")
        }
        if (previousFailure != null) failedThumbnailsStatusCode.remove(requestUrl)

        val response = chain.proceed(chain.request())
        if (!response.isSuccessful) {
            failedThumbnailsStatusCode.put(
                requestUrl,
                Failure(response.code, SystemClock.elapsedRealtime() + RETRY_COOLDOWN_MILLIS),
            )
        }

        return response
    }

    private const val RETRY_COOLDOWN_MILLIS = 5 * 60 * 1000L
}
