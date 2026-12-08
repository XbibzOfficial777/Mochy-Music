package com.mochyy.mochymusic.core.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XbibzReleasePolicyTest {
    @Test
    fun newPackageIdSelectsTimeSicChannelWithPlainSemVer() {
        assertTrue(isTimeSicBuild("id.xbibz.timesic", "1.0.0"))
        assertTrue(isTimeSicBuild("id.xbibz.timesic.debug", "1.0.0"))
        assertFalse(isTimeSicBuild("com.mochyy.mochymusic", "8.4.3"))
        // Keep recognizing the older fork marker in historical builds.
        assertTrue(isXbibzVersion("8.3.2-xbibz.7"))
        assertTrue(isXbibzVersion("8.3.2-XBIBZ.7"))
        assertFalse(isXbibzVersion("8.3.2 build#1226"))
    }

    @Test
    fun onlyPublishedTimeSicGmsReleasesOfferSignedForkAssets() {
        for (abi in listOf("arm64", "armeabi", "universal")) {
            assertTrue(isXbibzRelease("id.xbibz.timesic", abi, true, "1.0.0"))
        }
        assertTrue(isXbibzRelease("id.xbibz.timesic", "universal", true, "1.0.1-pre.1"))
        assertFalse(isXbibzRelease("id.xbibz.timesic.debug", "universal", true, "1.0.0"))
        assertFalse(isXbibzRelease("id.xbibz.timesic", "x86", true, "1.0.0"))
        assertFalse(isXbibzRelease("id.xbibz.timesic", "armeabi", false, "1.0.0"))
        assertFalse(isXbibzRelease("id.xbibz.timesic", "armeabi", true, "8.4.3-xbibz.25"))
        assertFalse(isXbibzRelease("mochi.bibz.app", "universal", true, "1.0.0"))
    }

    @Test
    fun matchesOnlyTheInstalledArchitecture() {
        val oldArm64 = "Mochy-Music-v8.2.3-xbibz.4-arm64-gms.apk"
        val arm64 = "TimeSic-v1.0.0-arm64-v8a-gms.apk"
        val arm32 = "TimeSic-v1.0.0-armeabi-v7a-gms.apk"
        val universal = "TimeSic-v1.0.0-universal-gms.apk"
        val decoys = listOf("SHA256SUMS.txt", "app-universal-foss.apk", "app-arm64-foss.apk", "app-universal-gms.apk.sig")
        val assets = listOf(oldArm64, arm64, arm32, universal) + decoys
        assertEquals(listOf(oldArm64, arm64), assets.filter { isCompatibleXbibzAsset("arm64", it) })
        assertEquals(listOf(arm32), assets.filter { isCompatibleXbibzAsset("armeabi", it) })
        assertEquals(listOf(universal), assets.filter { isCompatibleXbibzAsset("universal", it) })
        assertTrue(isCompatibleXbibzAsset("universal", "APP-UNIVERSAL-GMS.APK"))
        assertEquals(emptyList<String>(), assets.filter { isCompatibleXbibzAsset("x86", it) })
        assertTrue(isCompatibleXbibzAsset("armeabi", "APP-ARMEABI-V7A-GMS.APK"))
    }

    @Test
    fun deviceAbisPickTheMatchingSplitNotTheInstalledFlavor() {
        assertEquals("arm64", preferredXbibzArchitecture(arrayOf("arm64-v8a", "armeabi-v7a"), "universal"))
        assertEquals("armeabi", preferredXbibzArchitecture(arrayOf("armeabi-v7a"), "universal"))
        assertEquals("universal", preferredXbibzArchitecture(arrayOf("x86_64", "x86"), "universal"))
        assertEquals("arm64", preferredXbibzArchitecture(arrayOf("arm64-v8a"), "armeabi"))
    }

    @Test
    fun offeredAssetsAllowUniversalFallbackNeverTheOtherArm() {
        val arm64 = "TimeSic-v1.0.0-arm64-v8a-gms.apk"
        val arm32 = "TimeSic-v1.0.0-armeabi-v7a-gms.apk"
        val universal = "TimeSic-v1.0.0-universal-gms.apk"
        assertTrue(isOfferedXbibzAsset("arm64", arm64))
        assertTrue(isOfferedXbibzAsset("arm64", universal))
        assertFalse(isOfferedXbibzAsset("arm64", arm32))
        assertTrue(isOfferedXbibzAsset("armeabi", arm32))
        assertTrue(isOfferedXbibzAsset("armeabi", universal))
        assertFalse(isOfferedXbibzAsset("armeabi", arm64))
    }

    @Test
    fun stableTagsNeedAStableReleaseAndPreReleasesStayOptIn() {
        assertTrue(isEligibleXbibzUpdateTag("v1.0.0", prerelease = false, includePreRelease = false))
        assertFalse(isEligibleXbibzUpdateTag("v1.0.0", prerelease = true, includePreRelease = false))
        assertFalse(isEligibleXbibzUpdateTag("v1.0.1-pre.1", prerelease = true, includePreRelease = false))
        assertTrue(isEligibleXbibzUpdateTag("v1.0.0", prerelease = true, includePreRelease = true))
        assertTrue(isEligibleXbibzUpdateTag("v1.0.1-pre.1", prerelease = true, includePreRelease = true))
        assertFalse(isEligibleXbibzUpdateTag("v1.0.1-beta", prerelease = true, includePreRelease = true))
        assertFalse(isEligibleXbibzUpdateTag("v1.0.1-rc.2", prerelease = true, includePreRelease = true))
        assertFalse(isEligibleXbibzUpdateTag("v1.0.1-desktop-pre.1", prerelease = true, includePreRelease = true))
        assertFalse(isEligibleXbibzUpdateTag("v8.4.3-xbibz.25", prerelease = false, includePreRelease = true))
        assertFalse(isEligibleXbibzUpdateTag("1.0.0", prerelease = false, includePreRelease = true))
    }

    @Test
    fun missingAbiDoesNotFallBackToAnIncompatibleApk() {
        assertFalse(isCompatibleXbibzAsset("armeabi", "TimeSic-v1.0.0-arm64-gms.apk"))
        assertFalse(isCompatibleXbibzAsset("arm64", "TimeSic-v1.0.0-armeabi-v7a-gms.apk"))
        assertFalse(isCompatibleXbibzAsset("arm64", "app-arm64-v8a-gms.apk.sig"))
        assertFalse(isCompatibleXbibzAsset("universal", "TimeSic-v1.0.0-arm64-v8a-gms.apk"))
        assertFalse(isCompatibleXbibzAsset("universal", "TimeSic-v1.0.0-armeabi-v7a-gms.apk"))
        assertFalse(isCompatibleXbibzAsset("arm64", "TimeSic-v1.0.0-universal-gms.apk"))
        assertFalse(isCompatibleXbibzAsset("armeabi", "TimeSic-v1.0.0-universal-gms.apk"))
    }
}
