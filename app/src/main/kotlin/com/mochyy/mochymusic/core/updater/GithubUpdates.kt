package com.mochyy.mochymusic.core.updater

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import com.mochyy.mochymusic.BuildConfig
import com.mochyy.mochymusic.utils.UiNumberFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

const val GithubOwner = "realidkroo"
const val GithubRepo = "Mochy-Music"
const val TimeSicRepo = "XbibzOfficial777/TimeSic"

const val GithubProfileUrl = "https://github.com/$GithubOwner"
const val GithubRepoUrl = "https://github.com/$GithubOwner/$GithubRepo"
const val TimeSicRepoUrl = "https://github.com/$TimeSicRepo"
const val InstagramUrl = "https://www.instagram.com/furfurrfoxx/"
// Threads names follow the Instagram one
const val ThreadsUrl = "https://www.threads.net/@furfurrfoxx"
// dev spaces hides the discord row while this is blank
const val DiscordUrl = "https://discord.gg/NTmqVphbRY"

// The Xbibz APK has its own signing key. It must never offer an upstream APK as an update;
// keep the upstream owner above for attribution, and use a separate fork release channel here.
private const val ForkReleaseRepo = TimeSicRepo
// what the about sheet's "forked version" card opens
const val ForkRepoUrl = TimeSicRepoUrl
internal val isXbibzBuild: Boolean get() = isTimeSicBuild(BuildConfig.APPLICATION_ID, BuildConfig.VERSION_NAME)
internal val isXbibzReleaseBuild: Boolean
    get() = isXbibzRelease(
        applicationId = BuildConfig.APPLICATION_ID,
        architecture = BuildConfig.ARCHITECTURE,
        castAvailable = BuildConfig.CAST_AVAILABLE,
        version = BuildConfig.VERSION_NAME,
    )

private val ReleasesApi: String
    get() = if (isXbibzBuild) {
        "https://api.github.com/repos/$ForkReleaseRepo/releases?per_page=20"
    } else {
        "https://api.github.com/repos/$GithubOwner/$GithubRepo/releases?per_page=20"
    }

@Volatile
private var includePreReleaseUpdates: Boolean = false

fun includePreReleaseUpdatesEnabled(): Boolean = includePreReleaseUpdates

/** Call when the settings switch changes so the next GitHub read uses the new channel. */
fun setIncludePreReleaseUpdates(enabled: Boolean) {
    synchronized(cacheLock) {
        if (includePreReleaseUpdates == enabled) return
        includePreReleaseUpdates = enabled
        cachedResult = null
        cachedAt = 0L
    }
}

data class GithubRelease(
    val title: String,
    val tag: String,
    val version: String,
    val body: String,
    val htmlUrl: String,
    val apkUrl: String?,
    val apkName: String?,
    val apkSizeBytes: Long,
    val publishedAt: String,
    // GitHub pre-releases and numeric SemVer previews both belong to the opt-in Nightly channel.
    val isNightly: Boolean = false,
)

sealed interface UpdateState {
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: GithubRelease) : UpdateState
    data class Failed(val message: String) : UpdateState
}

// a release is x.y.z, a nightly adds a fourth number counting up from the release it was built on (8.3.2.1, 8.3.2.2, then 8.3.3)
data class FullVersion(
    val major: Int = 0,
    val minor: Int = 0,
    val patch: Int = 0,
    val buildNumber: Int = 0,
    val nightly: Int = 0,
    /** Numeric SemVer pre-release suffix; null is stable and -1 represents an unsuffixed `-pre`. */
    val preRelease: Int? = null,
) : Comparable<FullVersion> {
    override fun compareTo(other: FullVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        if (preRelease != null || other.preRelease != null) {
            when {
                preRelease == null -> return 1 // stable is newer than any pre-release of this version
                other.preRelease == null -> return -1
                preRelease != other.preRelease -> return preRelease.compareTo(other.preRelease)
            }
        }
        if (nightly != other.nightly) return nightly.compareTo(other.nightly)
        return buildNumber.compareTo(other.buildNumber)
    }

    // what people read: 8.3.2, 8.3.2.4 for a numeric nightly, or 1.0.1-pre.2 for a SemVer preview
    val name: String get() = when {
        preRelease != null && preRelease < 0 -> "$major.$minor.$patch-pre"
        preRelease != null -> "$major.$minor.$patch-pre.$preRelease"
        nightly > 0 -> "$major.$minor.$patch.$nightly"
        else -> "$major.$minor.$patch"
    }
}

private val VersionRegex = Regex("""(\d+)\.(\d+)(?:\.(\d+))?(?:\.(\d+))?""")
private val BuildNumberRegex = Regex("""(?:build#|\(#|#|\()(\d+)\)?""", RegexOption.IGNORE_CASE)
private val PreReleaseNumberRegex = Regex("""-pre(?:\.(\d+))?""", RegexOption.IGNORE_CASE)

fun parseFullVersion(text: String): FullVersion {
    val version = VersionRegex.find(text)?.groupValues
    val buildMatch = BuildNumberRegex.find(text)
    val forkBuildMatch = Regex("""-xbibz\.(\d+)""", RegexOption.IGNORE_CASE).find(text)
    val preReleaseMatch = PreReleaseNumberRegex.find(text)
    val buildNumber = buildMatch?.groupValues?.get(1)?.toIntOrNull()
        ?: forkBuildMatch?.groupValues?.get(1)?.toIntOrNull() ?: 0
    return FullVersion(
        major = version?.get(1)?.toIntOrNull() ?: 0,
        minor = version?.get(2)?.toIntOrNull() ?: 0,
        patch = version?.getOrNull(3)?.toIntOrNull() ?: 0,
        buildNumber = buildNumber,
        nightly = version?.getOrNull(4)?.toIntOrNull() ?: 0,
        preRelease = if (preReleaseMatch == null) null
            else preReleaseMatch.groupValues.getOrNull(1)?.toIntOrNull() ?: -1,
    )
}

private const val CacheTtlMillis = 15L * 60L * 1000L

// Upstream 8.2.3 is the first compatible release for the original package; TimeSic starts at 1.0.0.
private val FirstReleaseWithThisId: FullVersion
    get() = if (isXbibzBuild) FullVersion(major = 1, minor = 0, patch = 0)
    else FullVersion(major = 8, minor = 2, patch = 3)

/** A release with the version it was parsed to, so it can be compared without parsing again. */
private class ParsedRelease(val version: FullVersion, val release: GithubRelease)

private val cacheLock = Any()
private var cachedAt = 0L
private var cachedResult: Result<List<ParsedRelease>>? = null
private var inFlight: kotlinx.coroutines.Deferred<Result<List<ParsedRelease>>>? = null

private val updateScope = kotlinx.coroutines.CoroutineScope(
    kotlinx.coroutines.SupervisorJob() + Dispatchers.IO
)

/** Every published release, asked for once and shared for [CacheTtlMillis] unless [force]d. */
private suspend fun getReleases(force: Boolean): Result<List<ParsedRelease>> {
    val deferred = synchronized(cacheLock) {
        if (!force) {
            val cached = cachedResult
            if (cached != null && System.currentTimeMillis() - cachedAt < CacheTtlMillis) {
                return cached
            }
        }
        inFlight ?: updateScope.async { fetchReleases() }.also { inFlight = it }
    }

    val result = deferred.await()
    synchronized(cacheLock) {
        if (inFlight === deferred) inFlight = null
        if (result.isSuccess) {
            cachedResult = result
            cachedAt = System.currentTimeMillis()
        }
    }
    return result
}

// release only sees releases; nightly sees the prereleases and the releases, and takes the newest of all
private fun ParsedRelease.inChannel(channel: UpdateChannel) = channel == UpdateChannel.Nightly || !release.isNightly

/** The newest release on [channel], whatever is installed. */
suspend fun getLatestRelease(channel: UpdateChannel, force: Boolean = false): Result<GithubRelease?> =
    getReleases(force).map { list -> list.filter { it.inChannel(channel) }.maxByOrNull { it.version }?.release }

/**
 * What "Downgrade to" offers, null when there's none: on release, the newest release before the
 * installed x.y.z (an older build of the same version doesn't count); on nightly, the nightly before
 * this one. A nightly never steps down to a release, that can break the library.
 */
suspend fun getPreviousRelease(channel: UpdateChannel, force: Boolean = false): Result<GithubRelease?> {
    val installed = parseFullVersion(BuildConfig.VERSION_NAME).copy(buildNumber = 0)
    return getReleases(force).map { list ->
        when {
            channel == UpdateChannel.Release && installedIsNightly -> null
            channel == UpdateChannel.Release -> list.filter { !it.release.isNightly && it.version.copy(buildNumber = 0) < installed }
            !installedIsNightly -> null
            else -> list.filter { it.release.isNightly && it.version.copy(buildNumber = 0) < installed }
        }?.maxByOrNull { it.version }?.release
    }
}

private suspend fun fetchReleases(): Result<List<ParsedRelease>> = withContext(Dispatchers.IO) {
    runCatching {
        val connection = (URL(ReleasesApi).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "timesic-android")
        }
        val json = connection.inputStream.bufferedReader().use { it.readText() }
        val releases = JSONArray(json)
        val appArch = runCatching { BuildConfig.ARCHITECTURE }.getOrDefault("universal")
        val deviceArch = preferredXbibzArchitecture(Build.SUPPORTED_ABIS, appArch)

        buildList {
            for (i in 0 until releases.length()) {
                val release = releases.getJSONObject(i)
                if (release.optBoolean("draft", false)) continue

                val tag = release.optString("tag_name").orEmpty()
                // Stable: plain SemVer tags only. Pre-release tags are opt-in and still APK-only.
                if (isXbibzBuild &&
                    !isEligibleXbibzUpdateTag(
                        tag = tag,
                        prerelease = release.optBoolean("prerelease", false),
                        includePreRelease = includePreReleaseUpdates,
                    )
                ) continue
                val title = release.optString("name").orEmpty().ifBlank { tag }
                val fullVer = parseFullVersion("$title $tag")

                if (fullVer.major == 0 && fullVer.minor == 0 && fullVer.patch == 0) continue
                if (fullVer.copy(buildNumber = 0) < FirstReleaseWithThisId) continue

                val displayVersion = if (fullVer.buildNumber > 0) "${fullVer.name} (${fullVer.buildNumber})" else fullVer.name

                val assets = release.optJSONArray("assets")
                var selectedUrl: String? = null
                var selectedName: String? = null
                var selectedSize = 0L

                var universalUrl: String? = null
                var universalName: String? = null
                var universalSize = 0L

                var fallbackUrl: String? = null
                var fallbackName: String? = null
                var fallbackSize = 0L

                if (assets != null) {
                    for (a in 0 until assets.length()) {
                        val asset = assets.getJSONObject(a)
                        val name = asset.optString("name").orEmpty()
                        if (!name.endsWith(".apk", ignoreCase = true)) continue
                        // Never offer a different ABI or the official channel to a fork build.
                        // In particular, 32-bit-only devices cannot install an arm64 APK and
                        // some 64-bit-only devices cannot install an ARMv7 APK.
                        if (isXbibzBuild && (!isXbibzReleaseBuild || !isOfferedXbibzAsset(deviceArch, name))) continue
                        val url = asset.optString("browser_download_url").orEmpty()
                        if (url.isBlank()) continue
                        val size = asset.optLong("size", 0L)

                        if (deviceArch != "universal" && isCompatibleXbibzAsset(deviceArch, name)) {
                            selectedUrl = url
                            selectedName = name
                            selectedSize = size
                        } else if (isCompatibleXbibzAsset("universal", name) || name.contains("universal", ignoreCase = true)) {
                            universalUrl = url
                            universalName = name
                            universalSize = size
                        } else if (fallbackUrl == null) {
                            fallbackUrl = url
                            fallbackName = name
                            fallbackSize = size
                        }
                    }
                }

                val apkUrl = selectedUrl ?: universalUrl ?: if (isXbibzBuild) null else fallbackUrl
                val apkName = selectedName ?: universalName ?: if (isXbibzBuild) null else fallbackName
                val apkSize = when {
                    selectedUrl != null -> selectedSize
                    universalUrl != null -> universalSize
                    else -> if (isXbibzBuild) 0L else fallbackSize
                }
                if (isXbibzBuild && apkUrl == null) continue

                add(
                    ParsedRelease(
                        version = fullVer,
                        release = GithubRelease(
                            title = title,
                            tag = tag,
                            version = displayVersion,
                            body = release.optString("body").orEmpty(),
                            htmlUrl = release.optString("html_url").orEmpty().ifBlank {
                                "${if (isXbibzBuild) ForkRepoUrl else GithubRepoUrl}/releases"
                            },
                            apkUrl = apkUrl,
                            apkName = apkName,
                            apkSizeBytes = apkSize,
                            publishedAt = release.optString("published_at").orEmpty(),
                            isNightly = release.optBoolean("prerelease", false) || fullVer.preRelease != null,
                        ),
                    ),
                )
            }
        }
    }
}

fun isNewerThanInstalled(candidateVersionText: String): Boolean {
    val candidate = parseFullVersion(candidateVersionText)
    val installed = parseFullVersion(BuildConfig.VERSION_NAME)
    return candidate > installed
}

suspend fun downloadApk(
    context: Context,
    release: GithubRelease,
    onProgress: (Float) -> Unit,
): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
        val url = release.apkUrl ?: error("This release has no APK attached")
        val target = apkFileFor(context, release)

        if (isDownloaded(context, release)) {
            onProgress(1f)
            return@runCatching target
        }
        if (target.exists()) target.delete()

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "timesic-android")
        }
        val total = release.apkSizeBytes.takeIf { it > 0 }
            ?: connection.contentLengthLong.takeIf { it > 0 }
            ?: -1L

        connection.inputStream.use { input ->
            target.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var written = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    written += read
                    if (total > 0) onProgress((written.toFloat() / total).coerceIn(0f, 1f))
                }
            }
        }
        onProgress(1f)
        target
    }
}

fun apkFileFor(context: Context, release: GithubRelease): File =
    File(context.cacheDir, release.apkName ?: "mochy-update.apk")

fun isDownloaded(context: Context, release: GithubRelease): Boolean {
    val f = apkFileFor(context, release)
    if (!f.exists() || f.length() <= 0L) return false
    return release.apkSizeBytes <= 0L || f.length() == release.apkSizeBytes
}

fun canInstallPackages(context: Context): Boolean =
    android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O ||
        context.packageManager.canRequestPackageInstalls()

@android.annotation.SuppressLint("InlinedApi")
fun requestInstallPermission(context: Context) {
    // many tv boxes have no page for one app, so it falls back to the whole list, then security, then settings
    val pages = listOf(
        Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + context.packageName)),
        Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES),
        Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS),
        Intent(android.provider.Settings.ACTION_SETTINGS),
    )
    pages.firstOrNull { page ->
        runCatching { context.startActivity(page.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }
}

fun installApk(context: Context, apk: File): Boolean {
    if (!canInstallPackages(context)) {
        requestInstallPermission(context)
        return false
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", apk)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(intent); true }.getOrDefault(false)
}

fun formatBytes(bytes: Long): String = when {
    bytes <= 0 -> "unknown size"
    bytes >= 1_000_000 -> UiNumberFormat.decimal("%.1f MB", bytes / 1_000_000f)
    else -> UiNumberFormat.decimal("%.0f KB", bytes / 1000f)
}
