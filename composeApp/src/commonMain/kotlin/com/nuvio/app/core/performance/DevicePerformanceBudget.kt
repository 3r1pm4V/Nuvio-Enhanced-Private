package com.nuvio.app.core.performance

import kotlinx.coroutines.flow.MutableStateFlow

/** Pure policy shared by Android initialization and host tests. */
internal object DevicePerformancePolicy {
    const val MIB = 1024L * 1024L
    const val CONSTRAINED_RAM_BYTES = 4L * 1024L * MIB
    const val IMAGE_MEMORY_CAP_BYTES = 64L * MIB
    const val IMAGE_DISK_CACHE_BYTES = 180L * MIB

    fun isConstrained(isLowRamDevice: Boolean, totalRamBytes: Long): Boolean =
        isLowRamDevice || (totalRamBytes > 0L && totalRamBytes <= CONSTRAINED_RAM_BYTES)

    fun imageMemoryCacheBytes(heapBytes: Long): Long =
        if (heapBytes <= 0L) IMAGE_MEMORY_CAP_BYTES
        else (heapBytes * 0.12).toLong().coerceIn(1L, IMAGE_MEMORY_CAP_BYTES)

    fun libmpvCacheBytes(constrained: Boolean, sdkInt: Int): Int =
        (if (constrained || sdkInt < 27) 32 * MIB else 64 * MIB).toInt()

    fun ashSwarmGrainBudget(constrained: Boolean, sdkInt: Int): Int =
        if (constrained || sdkInt < 29) 2500 else 26000

    fun allowsRealtimeBackdrop(constrained: Boolean, sdkInt: Int): Boolean =
        !constrained && sdkInt >= 31
}

/**
 * Process-wide defaults for memory-constrained Android hardware. Non-Android
 * targets retain normal defaults; Android initializes before loading settings.
 */
internal object DevicePerformanceBudget {
    private val constrained = MutableStateFlow(false)
    private val realtimeBackdrop = MutableStateFlow(true)

    val isConstrained: Boolean get() = constrained.value
    val allowsRealtimeBackdrop: Boolean get() = realtimeBackdrop.value

    fun configure(isLowRamDevice: Boolean, totalRamBytes: Long, sdkInt: Int) {
        val low = DevicePerformancePolicy.isConstrained(isLowRamDevice, totalRamBytes)
        constrained.value = low
        realtimeBackdrop.value = DevicePerformancePolicy.allowsRealtimeBackdrop(low, sdkInt)
    }
}
