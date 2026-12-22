package com.nuvio.app.core.performance

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class DevicePerformanceMode { AUTO, LITE, BALANCED, PERFORMANCE }

/** Pure policy shared by Android initialization and host tests. */
internal object DevicePerformancePolicy {
    const val MIB = 1024L * 1024L
    const val CONSTRAINED_RAM_BYTES = 4L * 1024L * MIB
    const val IMAGE_MEMORY_CAP_BYTES = 64L * MIB
    const val IMAGE_DISK_CACHE_BYTES = 180L * MIB

    fun isConstrained(isLowRamDevice: Boolean, totalRamBytes: Long): Boolean =
        isLowRamDevice || (totalRamBytes > 0L && totalRamBytes <= CONSTRAINED_RAM_BYTES)

    fun effectiveMode(selected: DevicePerformanceMode, isLowRamDevice: Boolean, totalRamBytes: Long): DevicePerformanceMode = when {
        isConstrained(isLowRamDevice, totalRamBytes) -> DevicePerformanceMode.LITE
        selected != DevicePerformanceMode.AUTO -> selected
        totalRamBytes in 1L..(6L * 1024L * MIB) -> DevicePerformanceMode.BALANCED
        else -> DevicePerformanceMode.PERFORMANCE
    }

    fun imageMemoryCacheBytes(heapBytes: Long, mode: DevicePerformanceMode): Long {
        if (mode == DevicePerformanceMode.LITE) return imageMemoryCacheBytes(heapBytes)
        val cap = 96L * MIB
        return if (heapBytes <= 0L) cap else (heapBytes * 0.16).toLong().coerceIn(1L, cap)
    }

    fun libmpvCacheBytes(mode: DevicePerformanceMode, sdkInt: Int): Int = when {
        sdkInt < 27 || mode == DevicePerformanceMode.LITE -> (32 * MIB).toInt()
        mode == DevicePerformanceMode.BALANCED -> (48 * MIB).toInt()
        else -> (64 * MIB).toInt()
    }

    fun ashSwarmGrainBudget(mode: DevicePerformanceMode, sdkInt: Int): Int = when {
        sdkInt < 29 || mode == DevicePerformanceMode.LITE -> 2500
        mode == DevicePerformanceMode.BALANCED -> 8000
        else -> 26000
    }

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
    private val mode = MutableStateFlow(DevicePerformanceMode.PERFORMANCE)
    private val realtimeBackdrop = MutableStateFlow(true)
    private var preferenceWriter: ((DevicePerformanceMode) -> Boolean)? = null
    var selectedMode: DevicePerformanceMode = DevicePerformanceMode.AUTO
        private set

    val effectiveModeFlow: StateFlow<DevicePerformanceMode> = mode.asStateFlow()
    val effectiveMode: DevicePerformanceMode get() = mode.value
    val isConstrained: Boolean get() = effectiveMode == DevicePerformanceMode.LITE
    val allowsRealtimeBackdrop: Boolean get() = realtimeBackdrop.value
    val canSelectMode: Boolean get() = preferenceWriter != null

    fun configure(isLowRamDevice: Boolean, totalRamBytes: Long, sdkInt: Int,
                  selected: DevicePerformanceMode = DevicePerformanceMode.AUTO) {
        selectedMode = selected
        mode.value = DevicePerformancePolicy.effectiveMode(selected, isLowRamDevice, totalRamBytes)
        realtimeBackdrop.value = effectiveMode == DevicePerformanceMode.PERFORMANCE && sdkInt >= 31
    }

    fun installPreferenceWriter(writer: (DevicePerformanceMode) -> Boolean) {
        preferenceWriter = writer
    }

    // The active process deliberately keeps its existing cache budgets.
    fun saveMode(selected: DevicePerformanceMode): Boolean {
        if (preferenceWriter?.invoke(selected) != true) return false
        selectedMode = selected
        return true
    }
}
