package com.nuvio.app.core.poster

import coil3.intercept.Interceptor
import coil3.request.ImageResult
import coil3.request.ErrorResult
import coil3.request.crossfade
import com.nuvio.app.features.settings.ThemeSettingsRepository

/**
 * Coil interceptor that detects failed custom poster loads and retries with the
 * original poster URL stored in [memoryCacheKeyExtras] under [FALLBACK_URL_KEY].
 */
class CustomPosterFallbackInterceptor : Interceptor {

    companion object {
        const val FALLBACK_URL_KEY = "custom_poster_fallback_url"
    }

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val effectiveChain = if (ThemeSettingsRepository.reducedMotion.value) {
            chain.withRequest(chain.request.newBuilder().crossfade(false).build())
        } else chain
        val extras = effectiveChain.request.memoryCacheKeyExtras
        val hasFallback = extras.containsKey(FALLBACK_URL_KEY)

        val result = effectiveChain.proceed()

        if (result is ErrorResult && hasFallback) {
            val fallbackUrl = extras[FALLBACK_URL_KEY]
            if (!fallbackUrl.isNullOrBlank()) {
                val fallbackRequest = effectiveChain.request.newBuilder()
                    .data(fallbackUrl)
                    .memoryCacheKeyExtras(extras - FALLBACK_URL_KEY)
                    .build()
                return effectiveChain.withRequest(fallbackRequest).proceed()
            }
        }

        return result
    }
}
