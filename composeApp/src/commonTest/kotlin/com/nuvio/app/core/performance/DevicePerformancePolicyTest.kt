package com.nuvio.app.core.performance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DevicePerformancePolicyTest {
    private val mib = DevicePerformancePolicy.MIB
    private val threshold = DevicePerformancePolicy.CONSTRAINED_RAM_BYTES

    @Test fun recognizesFourGiBAndLowRamFlag() {
        assertTrue(DevicePerformancePolicy.isConstrained(false, 3_000_000_000L))
        assertTrue(DevicePerformancePolicy.isConstrained(false, threshold))
        assertFalse(DevicePerformancePolicy.isConstrained(false, threshold + 1))
        assertTrue(DevicePerformancePolicy.isConstrained(true, threshold + 1))
        assertFalse(DevicePerformancePolicy.isConstrained(false, 0))
        assertFalse(DevicePerformancePolicy.isConstrained(false, -1))
    }

    @Test fun profileSelectionProtectsLowRamAndPreservesHighRam() {
        val auto = DevicePerformanceMode.AUTO
        assertEquals(DevicePerformanceMode.LITE, DevicePerformancePolicy.effectiveMode(auto, false, threshold))
        assertEquals(DevicePerformanceMode.LITE, DevicePerformancePolicy.effectiveMode(DevicePerformanceMode.PERFORMANCE, false, threshold))
        assertEquals(DevicePerformanceMode.BALANCED, DevicePerformancePolicy.effectiveMode(auto, false, 5 * 1024 * mib))
        assertEquals(DevicePerformanceMode.PERFORMANCE, DevicePerformancePolicy.effectiveMode(auto, false, 8 * 1024 * mib))
        assertEquals(DevicePerformanceMode.LITE, DevicePerformancePolicy.effectiveMode(DevicePerformanceMode.LITE, false, 8 * 1024 * mib))
        assertEquals((48 * mib).toInt(), DevicePerformancePolicy.libmpvCacheBytes(DevicePerformanceMode.BALANCED, 35))
        assertEquals(96 * mib, DevicePerformancePolicy.imageMemoryCacheBytes(1024 * mib, DevicePerformanceMode.BALANCED))
        assertEquals(8000, DevicePerformancePolicy.ashSwarmGrainBudget(DevicePerformanceMode.BALANCED, 29))
    }

    @Test fun cacheUsesTwelvePercentUpTo64MiB() {
        assertEquals((128 * mib * 0.12).toLong(), DevicePerformancePolicy.imageMemoryCacheBytes(128 * mib))
        assertEquals(64 * mib, DevicePerformancePolicy.imageMemoryCacheBytes(1024 * mib))
        assertEquals(64 * mib, DevicePerformancePolicy.imageMemoryCacheBytes(0))
        assertEquals(180 * mib, DevicePerformancePolicy.IMAGE_DISK_CACHE_BYTES)
    }

    @Test fun mpvCacheKeepsExistingHighRamAndLegacyLimits() {
        assertEquals((32 * mib).toInt(), DevicePerformancePolicy.libmpvCacheBytes(true, 27))
        assertEquals((32 * mib).toInt(), DevicePerformancePolicy.libmpvCacheBytes(true, 35))
        assertEquals((64 * mib).toInt(), DevicePerformancePolicy.libmpvCacheBytes(false, 27))
        assertEquals((32 * mib).toInt(), DevicePerformancePolicy.libmpvCacheBytes(false, 26))
    }

    @Test fun grainsAndBackdropRespectGpuAndRamLimits() {
        assertEquals(2500, DevicePerformancePolicy.ashSwarmGrainBudget(true, 35))
        assertEquals(2500, DevicePerformancePolicy.ashSwarmGrainBudget(false, 28))
        assertEquals(26000, DevicePerformancePolicy.ashSwarmGrainBudget(false, 29))
        assertFalse(DevicePerformancePolicy.allowsRealtimeBackdrop(true, 35))
        assertFalse(DevicePerformancePolicy.allowsRealtimeBackdrop(false, 30))
        assertTrue(DevicePerformancePolicy.allowsRealtimeBackdrop(false, 31))
    }
}
