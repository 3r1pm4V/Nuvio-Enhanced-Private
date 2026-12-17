package com.nuvio.app.core.performance

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Process-wide defaults for memory-constrained Android hardware. Non-Android
 * targets retain normal defaults; Android initializes before loading settings.
 */
internal object DevicePerformanceBudget {
    private val constrained = MutableStateFlow(false)

    val isConstrained: Boolean get() = constrained.value

    fun configure(isLowRamDevice: Boolean, totalRamBytes: Long) {
        constrained.value = isLowRamDevice ||
            (totalRamBytes > 0L && totalRamBytes <= 3_500_000_000L)
    }
}
