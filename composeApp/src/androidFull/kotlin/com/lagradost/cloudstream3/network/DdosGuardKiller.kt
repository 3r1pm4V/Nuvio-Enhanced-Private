package com.lagradost.cloudstream3.network
import okhttp3.Interceptor
import okhttp3.Response
class DdosGuardKiller(private val alwaysBypass: Boolean): Interceptor {
    val savedCookiesMap: MutableMap<String, Map<String,String>> = mutableMapOf()
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(chain.request())
}
