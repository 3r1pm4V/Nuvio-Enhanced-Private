package com.lagradost.cloudstream3.network
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.Headers
class CloudflareKiller : Interceptor {
    companion object {
        const val TAG = "CloudflareKiller"
        fun parseCookieMap(cookie: String): Map<String,String> =
            cookie.split(';').mapNotNull { part ->
                val key = part.substringBefore('=').trim()
                val value = part.substringAfter('=', "").trim()
                if (key.isBlank() || value.isBlank()) null else key to value
            }.toMap()
    }
    val savedCookies: MutableMap<String, Map<String,String>> = mutableMapOf()
    fun getCookieHeaders(url: String): Headers = Headers.Builder().build()
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(chain.request())
}
