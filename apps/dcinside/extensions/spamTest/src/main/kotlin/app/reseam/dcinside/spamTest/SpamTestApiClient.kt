package app.reseam.dcinside.spamTest

import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

internal object SpamTestApiClient {
    private const val SEARCH_URL_PREFIX = "https://search.dcinside.com/post/sort/latest/q/"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun fetchSpamTestResults(title: String, callback: Callback): Call =
        client.newCall(Request.Builder().url(buildSearchUrl(title)).get().build()).also { it.enqueue(callback) }

    internal fun buildSearchUrl(title: String): String {
        val bytes = title.trim().toByteArray(StandardCharsets.UTF_8)
        return buildString(bytes.size * 3) {
            bytes.forEach { byte ->
                append('.')
                append((byte.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
            }
        }.let { SEARCH_URL_PREFIX + it }
    }
}
