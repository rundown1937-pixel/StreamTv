package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.example.BuildConfig
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject

sealed interface AppUpdateStatus {
    data object Idle : AppUpdateStatus
    data object Checking : AppUpdateStatus
    data class UpToDate(
        val currentVersion: String,
        val checkedTimestamp: Long = System.currentTimeMillis(),
    ) : AppUpdateStatus

    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseName: String,
        val releaseNotes: String,
        val downloadUrl: String,
        val githubReleaseUrl: String,
    ) : AppUpdateStatus

    data class Error(val message: String) : AppUpdateStatus
}

sealed interface AppDownloadState {
    data object Idle : AppDownloadState

    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : AppDownloadState {
        /** 0f..1f, or null when the server did not send a Content-Length. */
        val fraction: Float?
            get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }

    data class InstallPermissionRequired(val file: File) : AppDownloadState

    data class ReadyToInstall(val file: File) : AppDownloadState

    data class Failed(val message: String) : AppDownloadState
}

/** Parsed data of the newest GitHub release. */
internal data class GitHubReleaseInfo(
    val version: String,
    val releaseName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val htmlUrl: String,
)

/**
 * Checks GitHub Releases for a newer build and downloads the release APK.
 *
 * The repository is public, so the request is unauthenticated and can hit the
 * GitHub rate limit (60 requests per hour per IP). All network errors are turned
 * into [AppUpdateStatus.Error] so the UI stays usable offline.
 */
class AppUpdateRepository(private val context: Context) {

    companion object {
        private const val TAG = "AppUpdateRepo"
        const val GITHUB_REPO = "rundown1937-pixel/StreamTv"
        const val LATEST_RELEASE_API = "https://api.github.com/repos/$GITHUB_REPO/releases/latest"
        private const val PREF_FILE = "app_update_prefs"
        private const val KEY_LAST_CHECK = "last_check_at"
        private const val CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L // silent check once per 12 hours
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }

    private val _updateStatus = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)
    val updateStatus: StateFlow<AppUpdateStatus> = _updateStatus.asStateFlow()

    private val _downloadState = MutableStateFlow<AppDownloadState>(AppDownloadState.Idle)
    val downloadState: StateFlow<AppDownloadState> = _downloadState.asStateFlow()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
    }

    /** True when the last successful check was less than 12 hours ago. */
    fun wasCheckedRecently(): Boolean {
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)
        return last > 0L && (System.currentTimeMillis() - last) < CHECK_INTERVAL_MS
    }

    /**
     * Looks for a newer GitHub release.
     *
     * @param force when false, the call is skipped if a check ran in the last 12 hours.
     */
    suspend fun checkForUpdates(force: Boolean = true) = withContext(Dispatchers.IO) {
        if (_updateStatus.value is AppUpdateStatus.Checking) return@withContext
        if (!force && wasCheckedRecently()) {
            Log.d(TAG, "Skipping GitHub check: last check was under 12 hours ago")
            return@withContext
        }

        _updateStatus.value = AppUpdateStatus.Checking
        val currentVersion = normalizeVersion(BuildConfig.VERSION_NAME) ?: "1.0.0"

        try {
            val releaseJson = fetchLatestReleaseJson()
            if (releaseJson == null) {
                prefs.edit { putLong(KEY_LAST_CHECK, System.currentTimeMillis()) }
                return@withContext
            }

            val info = parseLatestRelease(releaseJson)
            prefs.edit { putLong(KEY_LAST_CHECK, System.currentTimeMillis()) }

            if (info == null) {
                Log.w(TAG, "GitHub release has no numeric version tag or name")
                _updateStatus.value = AppUpdateStatus.UpToDate(currentVersion)
                return@withContext
            }

            if (isNewerVersion(currentVersion, info.version)) {
                _updateStatus.value = AppUpdateStatus.UpdateAvailable(
                    currentVersion = currentVersion,
                    latestVersion = info.version,
                    releaseName = info.releaseName,
                    releaseNotes = info.releaseNotes,
                    downloadUrl = info.apkDownloadUrl ?: info.htmlUrl,
                    githubReleaseUrl = info.htmlUrl,
                )
                Log.d(TAG, "Update found: v${info.version} (installed: v$currentVersion)")
            } else {
                _updateStatus.value = AppUpdateStatus.UpToDate(currentVersion)
                Log.d(TAG, "App is up to date: v$currentVersion (GitHub latest: v${info.version})")
            }
        } catch (e: JSONException) {
            Log.e(TAG, "Unexpected GitHub payload", e)
            _updateStatus.value = AppUpdateStatus.Error("GitHub sent an unexpected answer. Try again later.")
        } catch (e: Exception) {
            Log.e(TAG, "GitHub update check failed", e)
            _updateStatus.value = AppUpdateStatus.Error(
                "Could not reach GitHub. Check your internet connection.",
            )
        }
    }

    /**
     * Downloads the release APK into cacheDir/updates/ and reports progress.
     * Returns the saved file, or null when the download failed.
     */
    suspend fun downloadUpdate(apkUrl: String): File? = withContext(Dispatchers.IO) {
        if (!apkUrl.startsWith("https://", ignoreCase = true)) {
            _downloadState.value = AppDownloadState.Failed("The update link is not secure (HTTPS).")
            return@withContext null
        }

        val targetDir = File(context.applicationContext.cacheDir, "updates").apply { mkdirs() }
        // Remove APKs from earlier attempts so the cache does not grow.
        targetDir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }
        val targetFile = File(targetDir, "streampulse-tv-update.apk")

        _downloadState.value = AppDownloadState.Downloading(bytesDownloaded = 0L, totalBytes = 0L)

        val request = Request.Builder()
            .url(apkUrl)
            .header("Accept", APK_MIME_TYPE)
            .header("User-Agent", userAgent())
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    _downloadState.value = AppDownloadState.Failed(
                        "Download failed (HTTP ${response.code}). Try again later.",
                    )
                    return@withContext null
                }
                val body = response.body
                val total = body.contentLength()
                var downloaded = 0L
                var lastReported = 0L

                body.byteStream().use { input ->
                    targetFile.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val shouldReport = (downloaded - lastReported) >= 262_144L ||
                                (total > 0L && downloaded >= total)
                            if (shouldReport) {
                                lastReported = downloaded
                                _downloadState.value = AppDownloadState.Downloading(
                                    bytesDownloaded = downloaded,
                                    totalBytes = if (total > 0L) total else 0L,
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L) {
                    targetFile.delete()
                    _downloadState.value = AppDownloadState.Failed("The downloaded file is empty.")
                    return@withContext null
                }

                _downloadState.value = AppDownloadState.ReadyToInstall(targetFile)
                Log.d(TAG, "Update APK saved: ${targetFile.absolutePath} ($downloaded bytes)")
                targetFile
            }
        } catch (e: IOException) {
            Log.e(TAG, "APK download failed", e)
            targetFile.delete()
            _downloadState.value = AppDownloadState.Failed(
                "Download stopped. Check your connection and try again.",
            )
            null
        }
    }

    fun setDownloadState(state: AppDownloadState) {
        _downloadState.value = state
    }

    fun resetDownloadState() {
        _downloadState.value = AppDownloadState.Idle
    }

    private fun userAgent(): String = "StreamPulseTV-Android/${BuildConfig.VERSION_NAME}"

    /** @return parsed JSON, or null when GitHub has no release (HTTP 404). */
    private fun fetchLatestReleaseJson(): JSONObject? {
        val request = Request.Builder()
            .url(LATEST_RELEASE_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", userAgent())
            .header("X-GitHub-Api-Version", "2022-11-28")
            .build()

        httpClient.newCall(request).execute().use { response ->
            when {
                response.isSuccessful -> {
                    val text = response.body.string()
                    return JSONObject(text)
                }
                response.code == 404 -> {
                    Log.w(TAG, "No GitHub release found for $GITHUB_REPO")
                    _updateStatus.value = AppUpdateStatus.Error("No release published on GitHub yet.")
                    return null
                }
                response.code == 403 || response.code == 429 -> {
                    Log.w(TAG, "GitHub rate limit reached (HTTP ${response.code})")
                    _updateStatus.value = AppUpdateStatus.Error(
                        "GitHub request limit reached. Try again in an hour.",
                    )
                    return null
                }
                else -> {
                    Log.w(TAG, "GitHub returned HTTP ${response.code}")
                    _updateStatus.value = AppUpdateStatus.Error(
                        "GitHub returned an error (HTTP ${response.code}).",
                    )
                    return null
                }
            }
        }
    }
}

/** Strips a leading "v"/"V" and keeps the first numeric version inside the text. */
internal fun normalizeVersion(raw: String): String? {
    val cleaned = raw.trim().removePrefix("v").removePrefix("V").trim()
    val directMatch = Regex("^\\d+(\\.\\d+)*").find(cleaned)
    if (directMatch != null) return directMatch.value
    val anywhere = Regex("\\d+(\\.\\d+)*").find(cleaned)
    return anywhere?.value
}

/** True when [latest] is a semantic version above [current]. Missing parts count as 0. */
internal fun isNewerVersion(current: String, latest: String): Boolean {
    val currentParts = normalizeVersion(current)?.split(".")?.mapNotNull(String::toIntOrNull).orEmpty()
    val latestParts = normalizeVersion(latest)?.split(".")?.mapNotNull(String::toIntOrNull).orEmpty()
    if (latestParts.isEmpty()) return false

    val maxLen = maxOf(currentParts.size, latestParts.size)
    for (i in 0 until maxLen) {
        val c = currentParts.getOrElse(i) { 0 }
        val l = latestParts.getOrElse(i) { 0 }
        if (l > c) return true
        if (l < c) return false
    }
    return false
}

/**
 * Reads tag_name, name, body and the first ".apk" asset from a GitHub release payload.
 * When the tag is not semantic (for example "Tv"), the version inside the release
 * title is used instead, so a tag naming mistake does not block updates.
 */
internal fun parseLatestRelease(json: JSONObject): GitHubReleaseInfo? {
    val tag = json.optString("tag_name", "").trim()
    val name = json.optString("name", "").trim()
    val notes = json.optString("body", "").trim().ifEmpty { "Bug fixes and performance improvements." }
    val htmlUrl = json.optString("html_url", "").trim()
        .ifEmpty { "https://github.com/${AppUpdateRepository.GITHUB_REPO}/releases/latest" }

    // Tag first ("v1.2.0"). If the tag has no number, use the release title
    // ("StreamTv v1.2.0") so a tag naming mistake does not block updates.
    val version = normalizeVersion(tag) ?: normalizeVersion(name) ?: return null

    var apkUrl: String? = null
    val assets = json.optJSONArray("assets")
    val assetCount = assets?.length() ?: 0
    for (i in 0 until assetCount) {
        val asset = assets?.optJSONObject(i) ?: continue
        val assetName = asset.optString("name", "")
        if (assetName.endsWith(".apk", ignoreCase = true)) {
            apkUrl = asset.optString("browser_download_url", "").trim().ifEmpty { null }
            if (apkUrl != null) break
        }
    }

    return GitHubReleaseInfo(
        version = version,
        releaseName = name.ifEmpty { "StreamPulse TV v$version" },
        releaseNotes = notes,
        apkDownloadUrl = apkUrl,
        htmlUrl = htmlUrl,
    )
}
