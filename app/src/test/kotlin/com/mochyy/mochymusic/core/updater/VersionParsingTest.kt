package com.mochyy.mochymusic.core.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionParsingTest {
    @Test
    fun forkRevisionsCompareWithinTheSameUpstreamVersion() {
        val installed = parseFullVersion("8.2.3-xbibz.1")
        val next = parseFullVersion("v8.2.3-xbibz.2")
        assertEquals(FullVersion(8, 2, 3, 1), installed)
        assertEquals(FullVersion(8, 2, 3, 2), next)
        assertTrue(next > installed)
    }

    @Test
    fun displayVersionRetainsForkRevision() {
        assertEquals(parseFullVersion("v8.2.3-xbibz.1"), parseFullVersion("8.2.3 (1)"))
        assertTrue(parseFullVersion("v8.2.4-xbibz.1") > parseFullVersion("v8.2.3-xbibz.99"))
    }

    @Test
    fun plainTimeSicSemVerAndPreReleaseTagsKeepTheirNumericVersion() {
        assertEquals(FullVersion(1, 0, 0), parseFullVersion("v1.0.0"))
        assertEquals(FullVersion(1, 0, 1, preRelease = 1), parseFullVersion("TimeSic 1.0.1-pre.1"))
    }

    @Test
    fun preReleaseSuffixesAdvanceAndTheStableTagSupersedesThem() {
        val first = parseFullVersion("v1.0.1-pre.1")
        val second = parseFullVersion("v1.0.1-pre.2")
        val unsuffixed = parseFullVersion("v1.0.1-pre")
        val stable = parseFullVersion("v1.0.1")

        val zero = parseFullVersion("v1.0.1-pre.0")

        assertEquals(FullVersion(1, 0, 1, preRelease = -1), unsuffixed)
        assertTrue(zero > unsuffixed)
        assertTrue(first > zero)
        assertTrue(second > first)
        assertTrue(stable > second)
        assertEquals("1.0.1-pre", unsuffixed.name)
        assertEquals("1.0.1-pre.0", zero.name)
        assertEquals("1.0.1-pre.2", second.name)
        assertTrue(parseFullVersion("v1.0.1.1") > stable)
    }

    @Test
    fun prereleaseSemVerStartsOnTheNightlyChannel() {
        assertTrue(isNightlyVersion("1.0.1-pre.1", isNightlyBuild = false))
        assertTrue(isNightlyVersion("8.3.2.4", isNightlyBuild = false))
        assertTrue(isNightlyVersion("1.0.0", isNightlyBuild = true))
        assertFalse(isNightlyVersion("1.0.0", isNightlyBuild = false))
    }

    @Test
    fun upstreamBuildNumbersStillParse() {
        assertEquals(FullVersion(8, 2, 3, 1188), parseFullVersion("8.2.3 build#1188"))
        assertEquals(FullVersion(8, 2, 3, 0), parseFullVersion("v8.2.3"))
    }
}
