package com.nuvio.app

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.ComponentCallbacks2
import android.content.pm.ApplicationInfo
import android.os.Build
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.disk.DiskCache
import okio.Path.Companion.toOkioPath
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.network.cachecontrol.CacheControlCacheStrategy
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import com.nuvio.app.core.performance.DevicePerformanceMode
import com.nuvio.app.core.performance.DevicePerformanceBudget
import com.nuvio.app.core.performance.DevicePerformancePolicy
import com.nuvio.app.core.network.DnsPlatform
import com.nuvio.app.core.network.SharedOkHttpClient
import com.nuvio.app.core.network.NetworkErrorInterceptor
import com.nuvio.app.core.poster.CustomPosterFallbackInterceptor
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

/**
 * Custom Application class that implements [SingletonImageLoader.Factory] to guarantee
 * the Coil ImageLoader (with [CustomPosterFallbackInterceptor]) is created before any
 * image request. Without this, Coil's auto-init ContentProvider creates the singleton
 * before MainActivity.onCreate, and interceptors registered later are ignored.
 */
class NuvioApplication : Application(), SingletonImageLoader.Factory {

    // Don't create an image loader just to evict images on an idle process.
    @Volatile private var imageLoaderCreated = false

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!imageLoaderCreated) return
        val cache = SingletonImageLoader.get(this).memoryCache ?: return
        when (level) {
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW,
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL,
            ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN,
            ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> cache.clear()
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE,
            ComponentCallbacks2.TRIM_MEMORY_BACKGROUND,
            ComponentCallbacks2.TRIM_MEMORY_MODERATE -> cache.trimToSize(cache.maxSize / 2L)
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (imageLoaderCreated) SingletonImageLoader.get(this).memoryCache?.clear()
    }

    override fun onCreate() {
        super.onCreate()
        updatePerformanceBudget(this)
        DnsPlatform.initialize(this)
    }

    @Synchronized
    private fun updatePerformanceBudget(context: Context) {
        if (DevicePerformanceBudget.canSelectMode) return
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        manager?.getMemoryInfo(info)
        val preferences = context.applicationContext.getSharedPreferences("device_performance", Context.MODE_PRIVATE)
        val selected = runCatching {
            DevicePerformanceMode.valueOf(preferences.getString("mode", "AUTO") ?: "AUTO")
        }.getOrDefault(DevicePerformanceMode.AUTO)
        DevicePerformanceBudget.configure(manager?.isLowRamDevice == true, info.totalMem, Build.VERSION.SDK_INT, selected)
        DevicePerformanceBudget.installPreferenceWriter { mode ->
            preferences.edit().putString("mode", mode.name).apply()
            true
        }
    }

    override fun newImageLoader(context: Context): ImageLoader {
        // The singleton may be created before Application.onCreate.
        updatePerformanceBudget(context)
        val mode = DevicePerformanceBudget.effectiveMode
        val constrained = mode != DevicePerformanceMode.PERFORMANCE
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val largeHeap = context.applicationInfo.flags and ApplicationInfo.FLAG_LARGE_HEAP != 0
        val heapMiB = if (largeHeap) manager?.largeMemoryClass else manager?.memoryClass
        val heapBytes = heapMiB?.takeIf { it > 0 }?.let { it * DevicePerformancePolicy.MIB }
            ?: Runtime.getRuntime().maxMemory()
        return ImageLoader.Builder(context)
            .crossfade(!constrained)
            .apply {
                if (constrained) {
                    memoryCache {
                        MemoryCache.Builder()
                            .maxSizeBytes(DevicePerformancePolicy.imageMemoryCacheBytes(heapBytes, mode))
                            .build()
                    }
                    diskCache {
                        DiskCache.Builder()
                            .directory(context.cacheDir.resolve("image_cache").toOkioPath())
                            .maxSizeBytes(DevicePerformancePolicy.IMAGE_DISK_CACHE_BYTES)
                            .build()
                    }
                }
            }
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .components {
                add(CustomPosterFallbackInterceptor())
                add(SvgDecoder.Factory())
                add(
                    KtorNetworkFetcherFactory(
                        httpClient = {
                            HttpClient(OkHttp) {
                                engine {
                                    preconfigured = SharedOkHttpClient.base
                                    addInterceptor(NetworkErrorInterceptor())
                                }
                            }
                        },
                        cacheStrategy = { CacheControlCacheStrategy() },
                    ),
                )
                // Keep artwork static on constrained devices; BitmapFactory can decode a GIF's first frame.
                if (!constrained) {
                    if (Build.VERSION.SDK_INT >= 28) {
                        add(AnimatedImageDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
            }
            .build()
            .also { imageLoaderCreated = true }
    }
}
