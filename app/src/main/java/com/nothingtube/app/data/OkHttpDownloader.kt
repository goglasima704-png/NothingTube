package com.nothingtube.app.data

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException

class OkHttpDownloader : Downloader() {
    companion object {
        val allowAuthInjection: ThreadLocal<Boolean> = ThreadLocal.withInitial { false }
    }

    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requestBody = when {
            dataToSend != null -> dataToSend.toRequestBody(null)
            httpMethod.equals("POST", ignoreCase = true) || httpMethod.equals("PUT", ignoreCase = true) ->
                ByteArray(0).toRequestBody("application/octet-stream".toMediaTypeOrNull())
            else -> null
        }

        val builder = okhttp3.Request.Builder()
            .method(httpMethod, requestBody)
            .url(url)
            .header("User-Agent", NetworkClient.USER_AGENT)
            .header("Accept-Language", "ru-RU,ru;q=0.9")

        var existingCookie: String? = null
        var clientNameHeader: String? = null

        for ((headerName, headerValues) in headers) {
            if (headerName.equals("Cookie", ignoreCase = true) && headerValues.isNotEmpty()) {
                existingCookie = headerValues.joinToString("; ")
            }
            if (headerName.equals("X-YouTube-Client-Name", ignoreCase = true) && headerValues.isNotEmpty()) {
                clientNameHeader = headerValues[0]
            }
            if (headerName.equals("Accept-Language", ignoreCase = true)) {
                continue
            }
            if (headerValues.size > 1) {
                builder.removeHeader(headerName)
                for (v in headerValues) {
                    builder.addHeader(headerName, v)
                }
            } else if (headerValues.size == 1) {
                builder.header(headerName, headerValues[0])
            }
        }

        val injectAuth = allowAuthInjection.get() == true
        val isYouTubeHost = url.contains("youtube.com", ignoreCase = true) ||
            url.contains("youtubei.googleapis.com", ignoreCase = true)
        val isWebCompatibleClient = clientNameHeader == null ||
            clientNameHeader == "1" ||
            clientNameHeader == "2" ||
            clientNameHeader == "7" ||
            clientNameHeader == "56"

        var finalCookie = existingCookie
        if (isYouTubeHost) {
            val hasPref = finalCookie?.contains("PREF=", ignoreCase = true) == true
            if (!hasPref) {
                finalCookie = if (finalCookie.isNullOrBlank()) {
                    "PREF=hl=ru&gl=RU"
                } else {
                    "$finalCookie; PREF=hl=ru&gl=RU"
                }
            }
        }

        if (injectAuth && isYouTubeHost && isWebCompatibleClient && YouTubeAuthManager.isLoggedIn()) {
            val authCookie = YouTubeAuthManager.getCookieString()
            if (!authCookie.isNullOrBlank()) {
                builder.removeHeader("X-Goog-Visitor-Id")
                finalCookie = YouTubeAuthManager.mergeCookies(finalCookie, authCookie)
                val hash = YouTubeAuthManager.buildSapisidHash("https://www.youtube.com")
                if (!hash.isNullOrBlank()) {
                    builder.header("Authorization", hash)
                    builder.header("X-Origin", "https://www.youtube.com")
                    builder.header("Origin", "https://www.youtube.com")
                    builder.header("X-Goog-AuthUser", "0")
                }
            }
        }

        if (!finalCookie.isNullOrBlank()) {
            builder.header("Cookie", finalCookie)
        }

        val shortUrl = url.substringAfter("://").take(42)
        try {
            NetworkClient.okHttpClient.newCall(builder.build()).execute().use { response ->
                NetworkClient.log("$httpMethod ${response.code} $shortUrl")
                if (response.code == 429) {
                    throw ReCaptchaException("YouTube запросил проверку (HTTP 429)", url)
                }
                val bodyString = response.body?.string() ?: ""
                val latestUrl = response.request.url.toString()
                return Response(
                    response.code,
                    response.message,
                    response.headers.toMultimap(),
                    bodyString,
                    latestUrl
                )
            }
        } catch (t: Throwable) {
            NetworkClient.log("ERR $shortUrl: ${t.javaClass.simpleName}")
            throw t
        }
    }
}
