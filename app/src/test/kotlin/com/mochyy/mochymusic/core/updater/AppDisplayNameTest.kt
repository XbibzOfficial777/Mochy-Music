package com.mochyy.mochymusic.core.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDisplayNameTest {
    @Test
    fun stableTimeSicStaysPlain() {
        assertFalse(isPreReleaseBranding("1.0.0", includePreRelease = false))
        assertEquals("TimeSic", appDisplayName("TimeSic", "1.0.0", false))
    }

    @Test
    fun optInPreReleaseChannelAddsBeta() {
        assertTrue(isPreReleaseBranding("1.0.0", includePreRelease = true))
        assertEquals("TimeSic (Beta)", appDisplayName("TimeSic", "1.0.0", true))
        assertEquals("TimeSic (Beta)", appDisplayName("TimeSic (Beta)", "1.0.0", true))
    }

    @Test
    fun preReleaseVersionAddsBetaEvenIfToggleOff() {
        assertTrue(isPreReleaseBranding("1.0.1-pre.1", includePreRelease = false))
        assertEquals("TimeSic (Beta)", appDisplayName("TimeSic", "1.0.1-pre.1", false))
    }
}
