package com.mochyy.mochymusic.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceHealthPolicyTest {
    @Test
    fun ramOptimizeShrinksCoilAndBuffers() {
        assertEquals(0.30, DeviceHealthPolicy.coilMaxSizePercent(false), 0.0)
        assertEquals(0.12, DeviceHealthPolicy.coilMaxSizePercent(true), 0.0)
        assertEquals(50_000, DeviceHealthPolicy.exoMinBufferMs(false))
        assertEquals(15_000, DeviceHealthPolicy.exoMinBufferMs(true))
        assertEquals(30_000, DeviceHealthPolicy.EXO_MAX_BUFFER_OPTIMIZED_MS)
        assertEquals(1_000, DeviceHealthPolicy.EXO_PLAYBACK_BUFFER_OPTIMIZED_MS)
        assertEquals(2_000, DeviceHealthPolicy.EXO_REBUFFER_OPTIMIZED_MS)
    }

    @Test
    fun fourGigabytePhonesDefaultToRamSavingButUsersKeepTheirChoice() {
        val fourGiB = 4L * 1024L * 1024L * 1024L
        val sixGiB = 6L * 1024L * 1024L * 1024L
        assertTrue(DeviceHealthPolicy.defaultRamOptimize(fourGiB, lowRamDevice = false))
        assertTrue(DeviceHealthPolicy.defaultRamOptimize(0L, lowRamDevice = true))
        assertEquals(4_831_838_208L, DeviceHealthPolicy.RAM_OPTIMIZE_DEFAULT_MAX_BYTES)
        assertTrue(DeviceHealthPolicy.defaultRamOptimize(DeviceHealthPolicy.RAM_OPTIMIZE_DEFAULT_MAX_BYTES, lowRamDevice = false))
        assertFalse(DeviceHealthPolicy.defaultRamOptimize(DeviceHealthPolicy.RAM_OPTIMIZE_DEFAULT_MAX_BYTES + 1L, lowRamDevice = false))
        assertFalse(DeviceHealthPolicy.defaultRamOptimize(sixGiB, lowRamDevice = false))
    }

    @Test
    fun widgetTicksSlowWhenSaving() {
        assertEquals(1_000L, DeviceHealthPolicy.widgetIntervalMs(false, false))
        assertEquals(2_500L, DeviceHealthPolicy.widgetIntervalMs(true, false))
        assertEquals(5_000L, DeviceHealthPolicy.widgetIntervalMs(true, true))
    }

    @Test
    fun thermalCoolDropsExtras() {
        assertTrue(DeviceHealthPolicy.allowHighRefresh(false))
        assertFalse(DeviceHealthPolicy.allowHighRefresh(true))
        assertFalse(DeviceHealthPolicy.allowHeavyVisuals(true))
        assertFalse(DeviceHealthPolicy.suppressHaptics(true, 0))
        assertTrue(DeviceHealthPolicy.suppressHaptics(true, 2))
    }

    @Test
    fun trimsDecodedArtWithoutClearOrVisibleScreenThrash() {
        assertEquals(500L, DeviceHealthPolicy.coilTrimTargetBytes(1_000, true, 10))
        assertEquals(750L, DeviceHealthPolicy.coilTrimTargetBytes(1_000, false, 10))
        assertEquals(250L, DeviceHealthPolicy.coilTrimTargetBytes(1_000, true, 15))
        assertEquals(250L, DeviceHealthPolicy.coilTrimTargetBytes(1_000, false, 20))
        assertEquals(125L, DeviceHealthPolicy.coilTrimTargetBytes(1_000, true, 20))
        assertEquals(0L, DeviceHealthPolicy.coilTrimTargetBytes(1_000, false, 40))
        assertEquals(null, DeviceHealthPolicy.coilTrimTargetBytes(1_000, false, 9))
        assertEquals(null, DeviceHealthPolicy.coilTrimTargetBytes(0, true, 40))
    }

    @Test
    fun ramUsedAndFormat() {
        assertEquals(3_000L, DeviceHealthPolicy.ramUsedBytes(10_000, 7_000))
        assertEquals(0L, DeviceHealthPolicy.ramUsedBytes(1_000, 1_500))
        assertEquals("0 B", DeviceHealthPolicy.formatBytes(0))
        assertEquals("512 KB", DeviceHealthPolicy.formatBytes(512 * 1024L))
    }
}
