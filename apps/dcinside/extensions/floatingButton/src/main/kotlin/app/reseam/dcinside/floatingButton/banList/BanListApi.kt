package app.reseam.dcinside.floatingButton.banList

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.util.concurrent.TimeUnit

internal data class IdentifierSearchResponse(
    val headers: List<String>,
    val rows: List<JSONObject>,
)

internal data class IngestResult(
    val inserted: Int,
    val snapshotStatus: String,
    val snapshotRows: Int,
    val snapshotMessage: String?,
)

internal object BanListApi {
    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private const val SIGN_ORIGIN = "https://sign.dcinside.com"
    private const val REDIRECT_URL = "https://www.dcinside.com/"
    private const val USER_AGENT = "Mozilla/5.0"

    /** 서버의 현재 최신 기록. 기록이 없으면 null. */
    fun getLatestData(galleryId: String): JSONObject? {
        val response = apiRequest(apiUrl("latest", mapOf("gallery" to galleryId)))
        requireSuccess(response)
        return response.optJSONObject("latest")
    }

    fun searchIdentifier(galleryId: String, identifier: String): IdentifierSearchResponse {
        val response = apiRequest(
            apiUrl("search", mapOf("gallery" to galleryId, "identifier" to identifier)),
        )
        requireSuccess(response)
        val headerArray = response.optJSONArray("headers")
            ?: throw IOException("서버 응답에 headers가 없습니다.")
        val rowArray = response.optJSONArray("rows")
            ?: throw IOException("서버 응답에 rows가 없습니다.")
        return IdentifierSearchResponse(
            headers = List(headerArray.length()) { headerArray.optString(it) },
            rows = List(rowArray.length()) { rowArray.optJSONObject(it) ?: JSONObject() },
        )
    }

    /**
     * 수집한 기록(최신순)을 업로드한다. 한 번에 보낼 수 있는 건수를 넘기므로
     * 오래된 묶음부터 나눠 보내고, 묶음마다 직전까지 서버에 저장된 최신 기록을 latest로 보낸다.
     * 중간에 실패해도 다음 실행에서 서버의 최신 기록 이후만 다시 수집하므로 이어서 올릴 수 있다.
     */
    fun ingest(galleryId: String, records: JSONArray, latestData: JSONObject?): IngestResult {
        val total = records.length()
        if (total == 0) return IngestResult(0, "skipped", 0, null)
        var latest = latestData?.takeIf { it.length() > 0 }?.let(::recordOf)
        var inserted = 0
        var snapshotStatus = "skipped"
        var snapshotRows = 0
        var snapshotMessage: String? = null
        val chunkCount = (total + INGEST_CHUNK_SIZE - 1) / INGEST_CHUNK_SIZE
        for (chunk in chunkCount - 1 downTo 0) {
            val start = chunk * INGEST_CHUNK_SIZE
            val end = minOf(start + INGEST_CHUNK_SIZE, total)
            val slice = JSONArray()
            for (index in start until end) slice.put(recordOf(records.getJSONObject(index)))
            val body = JSONObject()
                .put("galleryId", galleryId)
                .put("latest", latest ?: JSONObject.NULL)
                .put("records", slice)
            // 가장 최신 묶음(chunk 0)이 마지막에 올라가므로 그때만 웹 스냅샷을 갱신한다.
            val query = if (chunk == 0) mapOf("snapshot" to "true") else emptyMap()
            val response = apiRequest(apiUrl("records", query), body)
            requireSuccess(response)
            inserted += response.optJSONObject("database")?.optInt("inserted", end - start) ?: (end - start)
            if (chunk == 0) {
                val snapshot = response.optJSONObject("snapshot")
                snapshotStatus = snapshot?.optString("status").orEmpty().ifBlank { "unknown" }
                snapshotRows = snapshot?.optInt("rows") ?: 0
                snapshotMessage = snapshot?.optString("message")?.takeIf(String::isNotBlank)
            }
            latest = recordOf(records.getJSONObject(start))
        }
        return IngestResult(inserted, snapshotStatus, snapshotRows, snapshotMessage)
    }

    @Throws(IOException::class, JSONException::class)
    fun resolveGalleryPath(galleriesJson: String, galleryId: String): String {
        if (galleryId.isBlank()) throw JSONException("현재 갤러리 ID를 확인할 수 없습니다.")
        val galleries = JSONArray(galleriesJson)
        for (index in 0 until galleries.length()) {
            val gallery = galleries.optJSONObject(index) ?: continue
            if (galleryId != gallery.optString("id").trim()) continue
            val path = gallery.optString("path").trim()
            if (path in setOf("mgallery", "gallery", "mini")) return path
            throw JSONException("갤러리 $galleryId 의 path는 mgallery, gallery, mini 중 하나여야 합니다.")
        }
        throw JSONException("GALLERIES_JSON에 현재 갤러리 $galleryId 설정이 없습니다.")
    }

    fun collectBanList(galleryId: String, latestData: JSONObject?): JSONArray {
        val path = resolveGalleryPath(BanListSettings.galleriesJsonValue, galleryId)
        val session = login(BanListSettings.dcinsideUserIdValue, BanListSettings.dcinsidePasswordValue)
        val firstPage = fetchPage(session, path, galleryId, 1)
        var lastPage = BanListHtmlParser.extractLastPage(firstPage, 1)
        val collected = mutableListOf<JSONObject>()
        if (appendUntilDuplicate(collected, BanListHtmlParser.parsePage(firstPage), latestData)) {
            return collected.toJsonArray()
        }

        var page = 2
        while (page <= lastPage) {
            val document = fetchPage(session, path, galleryId, page)
            lastPage = maxOf(lastPage, BanListHtmlParser.extractLastPage(document, page))
            if (appendUntilDuplicate(collected, BanListHtmlParser.parsePage(document), latestData)) break
            page++
        }
        return collected.toJsonArray()
    }

    private fun apiUrl(endpoint: String, query: Map<String, String> = emptyMap()): HttpUrl {
        val base = BanListSettings.banListApiUrlValue.trim().trimEnd('/')
        if (base.isEmpty()) throw IOException("API 주소가 설정되지 않았습니다.")
        val builder = "$base/api/v1/archive/$endpoint".toHttpUrlOrNull()?.newBuilder()
            ?: throw IOException("API 주소 형식이 올바르지 않습니다. 예: https://nahida.dev")
        query.forEach { (name, value) -> builder.addQueryParameter(name, value) }
        return builder.build()
    }

    /** body가 null이면 GET, 아니면 JSON POST. 인증은 Bearer API 키로만 한다. */
    private fun apiRequest(url: HttpUrl, body: JSONObject? = null): JSONObject {
        val key = BanListSettings.banListApiKeyValue.trim()
        if (key.isEmpty()) throw IOException("API 키가 설정되지 않았습니다.")
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $key")
            .header("Accept", "application/json")
            .apply {
                if (body == null) get() else post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            }
            .build()
        apiClient.newCall(request).execute().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) {
                val message = runCatching { JSONObject(text).optString("message") }.getOrNull()
                throw IOException(message?.takeIf(String::isNotBlank) ?: "서버 요청 실패 (HTTP ${response.code})")
            }
            return try {
                JSONObject(text)
            } catch (error: JSONException) {
                throw IOException("서버 응답 JSON을 읽지 못했습니다.", error)
            }
        }
    }

    private fun requireSuccess(response: JSONObject) {
        if (response.optString("status") != "success") {
            throw IOException(response.optString("message").ifBlank { "서버 요청이 실패했습니다." })
        }
    }

    /** 서버가 받는 7개 필드만 문자열로 추려 보낸다. */
    private fun recordOf(source: JSONObject): JSONObject {
        val record = JSONObject()
        RECORD_KEYS.forEach { key -> record.put(key, source.optString(key)) }
        return record
    }

    private fun login(userId: String, password: String): AuthenticatedSession {
        if (userId.isBlank() || password.isEmpty()) throw IOException("DCInside 계정 정보가 설정되지 않았습니다.")
        val cookieJar = MemoryCookieJar()
        val client = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val loginPageUrl = HttpUrl.Builder()
            .scheme("https")
            .host("sign.dcinside.com")
            .addPathSegment("login")
            .addQueryParameter("s_url", REDIRECT_URL)
            .build()
        val loginHtml = executeText(client, Request.Builder().url(loginPageUrl)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("User-Agent", USER_AGENT)
            .get().build(), "DCInside 로그인 페이지 요청")
        val ciToken = inputValue(loginHtml, "ci_t")
            ?: throw IOException("로그인 페이지에서 ci_t 값을 찾지 못했습니다.")
        // 로그인 페이지가 발급한 s_url은 이미 인코딩된 값이며, 서버는 그 값을 그대로 돌려받아야 통과시킨다.
        val sUrl = inputValue(loginHtml, "s_url") ?: REDIRECT_URL

        val form = FormBody.Builder(Charsets.UTF_8)
            .add("ci_t", ciToken)
            .add("s_url", sUrl)
            .add("tieup", "")
            .add("url", "")
            .add("ssl", "Y")
            .add("user_id", userId)
            .add("pw", password)
            .build()
        val responseHtml = executeText(client, Request.Builder()
            .url("$SIGN_ORIGIN/login/member_check")
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Origin", SIGN_ORIGIN)
            .header("Referer", loginPageUrl.toString())
            .header("User-Agent", USER_AGENT)
            .post(form)
            .build(), "DCInside 로그인")
        if (responseHtml.contains("잘못된 접근")) {
            throw IOException("DCInside 로그인 요청이 거절되었습니다(잘못된 접근). 로그인 양식이 변경되었을 수 있습니다.")
        }
        val loginFormStillVisible = inputTag(responseHtml, "user_id") != null || inputTag(responseHtml, "pw") != null
        if (!cookieJar.hasSessionCookie() && loginFormStillVisible) {
            throw IOException("DCInside 로그인이 완료되지 않았습니다. 계정 또는 추가 인증을 확인하세요.")
        }
        return AuthenticatedSession(client)
    }

    private fun fetchPage(session: AuthenticatedSession, path: String, galleryId: String, page: Int): Document {
        val url = HttpUrl.Builder()
            .scheme("https")
            .host("gall.dcinside.com")
            .addPathSegment(path)
            .addPathSegment("management")
            .addPathSegment("block")
            .addQueryParameter("id", galleryId)
            .addQueryParameter("p", page.toString())
            .build()
        val referer = url.newBuilder().setQueryParameter("p", maxOf(1, page - 1).toString()).build()
        val html = executeText(session.client, Request.Builder().url(url)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Referer", referer.toString())
            .header("User-Agent", USER_AGENT)
            .get().build(), "차단 목록 ${page}페이지 요청")
        if (html.length > MAX_PAGE_LENGTH) throw IOException("차단 목록 ${page}페이지 응답이 너무 큽니다.")
        val document = Jsoup.parse(html)
        if (!BanListHtmlParser.hasRows(document)) {
            if (inputTag(html, "user_id") != null || html.contains("sign.dcinside.com/login", ignoreCase = true)) {
                throw IOException("DCInside 로그인 세션이 유지되지 않았습니다.")
            }
            throw IOException("차단 목록 ${page}페이지에서 목록 행을 찾지 못했습니다.")
        }
        return document
    }

    private fun executeText(client: OkHttpClient, request: Request, operation: String): String =
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("$operation 실패 (HTTP ${response.code})")
            response.body.string()
        }

    private fun inputValue(html: String, name: String): String? {
        val tag = inputTag(html, name) ?: return null
        return Regex("\\bvalue\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
            .find(tag)?.groupValues?.getOrNull(1)
    }

    private fun inputTag(html: String, name: String): String? =
        Regex("<input\\b[^>]*\\bname\\s*=\\s*[\"']${Regex.escape(name)}[\"'][^>]*>", RegexOption.IGNORE_CASE)
            .find(html)?.value

    private fun appendUntilDuplicate(
        output: MutableList<JSONObject>,
        pageRecords: List<JSONObject>,
        latestData: JSONObject?,
    ): Boolean {
        for (record in pageRecords) {
            if (latestData != null && sameRecord(record, latestData)) return true
            output += record
        }
        return false
    }

    private fun sameRecord(a: JSONObject, b: JSONObject): Boolean =
        RECORD_KEYS.all { key -> a.optString(key) == b.optString(key) }

    private data class AuthenticatedSession(val client: OkHttpClient)

    private class MemoryCookieJar : CookieJar {
        private val cookies = mutableMapOf<String, Cookie>()

        @Synchronized
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            cookies.forEach { cookie ->
                val key = "${cookie.domain}|${cookie.path}|${cookie.name}"
                if (cookie.expiresAt <= System.currentTimeMillis()) this@MemoryCookieJar.cookies.remove(key) else this@MemoryCookieJar.cookies[key] = cookie
            }
        }

        @Synchronized
        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val now = System.currentTimeMillis()
            cookies.entries.removeAll { it.value.expiresAt <= now }
            return cookies.values.filter { it.matches(url) }
        }

        @Synchronized
        fun hasSessionCookie() = cookies.values.any {
            it.name.matches(Regex("(?i).*(sso_token|PHPSESSID|csid).*"))
        }
    }

    private const val MAX_PAGE_LENGTH = 2_000_000
    private const val INGEST_CHUNK_SIZE = 1000
    private val RECORD_KEYS = listOf("nickname", "identifier", "content", "reason", "duration", "dateTime", "manager")
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
}
