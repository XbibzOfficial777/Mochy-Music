package com.mochyy.mochymusic.core.updater

internal const val TimeSicApplicationId = "id.xbibz.timesic"

/** Old builds used a version suffix to identify the fork; keep recognizing those tags for history. */
internal fun isXbibzVersion(version: String): Boolean = version.contains("-xbibz.", ignoreCase = true)

/**
 * The new package id is the durable channel marker. The suffix check is retained only for old
 * builds still in the repository; TimeSic 1.0.0 intentionally uses plain SemVer.
 */
internal fun isTimeSicBuild(applicationId: String, version: String): Boolean =
    applicationId == TimeSicApplicationId ||
        applicationId.startsWith("$TimeSicApplicationId.") ||
        isXbibzVersion(version)

private val StableTimeSicTag = Regex("""^v\d+\.\d+\.\d+$""", RegexOption.IGNORE_CASE)
private val PreReleaseTimeSicTag = Regex(
    """^v\d+\.\d+\.\d+-pre(?:\.\d+)?$""",
    RegexOption.IGNORE_CASE,
)
private val StableTimeSicVersion = Regex("""^\d+\.\d+\.\d+$""")
private val PreReleaseTimeSicVersion = Regex("""^\d+\.\d+\.\d+-pre(?:\.\d+)?$""", RegexOption.IGNORE_CASE)

/** Stable channel: `v1.0.0` only, never a GitHub pre-release. Pre-releases are opt-in. */
internal fun isEligibleXbibzUpdateTag(
    tag: String,
    prerelease: Boolean,
    includePreRelease: Boolean,
): Boolean {
    val stable = StableTimeSicTag.matches(tag)
    val preRelease = PreReleaseTimeSicTag.matches(tag)
    if (includePreRelease) return stable || preRelease
    return !prerelease && stable
}

/** Only the three published GMS flavors may offer our signed fork assets. */
internal fun isXbibzRelease(
    applicationId: String,
    architecture: String,
    castAvailable: Boolean,
    version: String,
): Boolean = applicationId == TimeSicApplicationId &&
    architecture in setOf("arm64", "armeabi", "universal") && castAvailable &&
    (StableTimeSicVersion.matches(version) || PreReleaseTimeSicVersion.matches(version))

/**
 * ABI of the phone, not of the APK currently installed. A 64-bit phone that happened to
 * install the universal build should still be offered the arm64 APK next time.
 */
internal fun preferredXbibzArchitecture(
    supportedAbis: Array<out String>,
    buildArchitecture: String,
): String {
    val abis = supportedAbis.map { it.lowercase() }
    when {
        abis.any { it == "arm64-v8a" } -> return "arm64"
        abis.any { it == "armeabi-v7a" || it == "armeabi" } -> return "armeabi"
    }
    return when (buildArchitecture.lowercase()) {
        "arm64", "armeabi", "universal" -> buildArchitecture.lowercase()
        else -> "universal"
    }
}

/** Exact ABI match, plus universal as a last-resort file that every device can install. */
internal fun isOfferedXbibzAsset(deviceArchitecture: String, fileName: String): Boolean =
    isCompatibleXbibzAsset(deviceArchitecture, fileName) ||
        isCompatibleXbibzAsset("universal", fileName)

/** Match the TimeSic GMS asset naming convention without cross-ABI fallbacks. */
internal fun isCompatibleXbibzAsset(architecture: String, fileName: String): Boolean {
    val pattern = when (architecture) {
        "arm64" -> Regex("""(?:^|[-_])arm64(?:-v8a)?[-_]gms\.apk$""", RegexOption.IGNORE_CASE)
        "armeabi" -> Regex("""(?:^|[-_])(?:armeabi(?:-v7a)?|armv7a?)[-_]gms\.apk$""", RegexOption.IGNORE_CASE)
        "universal" -> Regex("""(?:^|[-_])universal[-_]gms\.apk$""", RegexOption.IGNORE_CASE)
        else -> return false
    }
    return pattern.containsMatchIn(fileName)
}
