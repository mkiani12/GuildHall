package com.example.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Metadata parsed from the GitHub Latest Releases API for mkiani12/GuildHall.
 */
data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkAssetName: String?,
    val publishedAt: String,
) {
    /** Direct APK asset download link when published, falling back to the release page. */
    val preferredDownloadUrl: String
        get() = apkDownloadUrl?.takeIf { it.isNotBlank() } ?: htmlUrl
}

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String, val latestTag: String?) : UpdateCheckState
    data class UpdateAvailable(
        val release: GitHubReleaseInfo,
        val currentVersion: String,
    ) : UpdateCheckState
    data class NoReleasesYet(val currentVersion: String) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

/**
 * Play-safe GitHub Releases update checker for https://github.com/mkiani12/GuildHall.
 * Queries the public GitHub Releases API, compares semantic versions, notifies the user,
 * and launches the verified GitHub APK / release link in the system browser only if the user approves.
 */
object GitHubReleaseUpdater {

    const val REPO_OWNER = "mkiani12"
    const val REPO_NAME = "GuildHall"
    const val REPO_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    const val RELEASES_WEB_URL = "$REPO_WEB_URL/releases"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    suspend fun checkLatestRelease(
        currentVersion: String,
        endpointUrl: String = LATEST_RELEASE_API_URL,
    ): UpdateCheckState = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(endpointUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_500
                readTimeout = 7_500
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "GuildHall-Android/$currentVersion")
            }
            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
                    val release = parseReleaseJson(body)
                        ?: return@withContext UpdateCheckState.Error("Invalid release response from GitHub.")
                    if (isNewerVersion(latestTag = release.tagName, currentVersion = currentVersion)) {
                        UpdateCheckState.UpdateAvailable(release = release, currentVersion = currentVersion)
                    } else {
                        UpdateCheckState.UpToDate(currentVersion = currentVersion, latestTag = release.tagName)
                    }
                }
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    UpdateCheckState.NoReleasesYet(currentVersion = currentVersion)
                }
                403 -> {
                    UpdateCheckState.Error("GitHub API rate limit reached. Try again shortly.")
                }
                else -> {
                    UpdateCheckState.Error("GitHub returned HTTP $code.")
                }
            }
        } catch (e: Exception) {
            UpdateCheckState.Error(e.message?.take(120) ?: "Unable to reach GitHub right now.")
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    /**
     * Parses a GitHub `/releases/latest` JSON payload into [GitHubReleaseInfo].
     */
    fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? {
        return runCatching {
            val obj = JSONObject(rawJson)
            val tagName = obj.optString("tag_name").trim()
            if (tagName.isBlank()) return null
            val releaseName = obj.optString("name").trim().ifBlank { tagName }
            val body = obj.optString("body").trim()
            val htmlUrl = obj.optString("html_url").trim().ifBlank { RELEASES_WEB_URL }
            val publishedAt = obj.optString("published_at").trim()

            var apkUrl: String? = null
            var apkName: String? = null
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name").trim()
                    val dlUrl = asset.optString("browser_download_url").trim()
                    if (name.endsWith(".apk", ignoreCase = true) && dlUrl.startsWith("https://")) {
                        apkUrl = dlUrl
                        apkName = name
                        break
                    }
                }
            }

            GitHubReleaseInfo(
                tagName = tagName,
                releaseName = releaseName,
                releaseNotes = body,
                htmlUrl = htmlUrl,
                apkDownloadUrl = apkUrl,
                apkAssetName = apkName,
                publishedAt = publishedAt,
            )
        }.getOrNull()
    }

    /**
     * Compares semantic version tags such as `v1.2.0` vs `1.0.0` or `v2.0.1-rc1` vs `2.0.0`.
     * Returns true strictly when [latestTag] is newer than [currentVersion].
     */
    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latest = parseSemVer(latestTag)
        val current = parseSemVer(currentVersion)
        val maxLen = maxOf(latest.parts.size, current.parts.size)
        for (i in 0 until maxLen) {
            val l = latest.parts.getOrElse(i) { 0 }
            val c = current.parts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        // Stable release (no pre-release suffix) is newer than a pre-release of the same number
        if (latest.preRelease.isEmpty() && current.preRelease.isNotEmpty()) return true
        return false
    }

    private data class ParsedSemVer(val parts: List<Int>, val preRelease: String)

    private fun parseSemVer(raw: String): ParsedSemVer {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val core = cleaned.substringBefore("-").substringBefore("+")
        val pre = if (cleaned.contains("-")) cleaned.substringAfter("-").substringBefore("+") else ""
        val parts = core.split(".").map { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
        return ParsedSemVer(parts.ifEmpty { listOf(0) }, pre)
    }

    /**
     * Play-safe external browser launch for the chosen GitHub release/APK URL.
     */
    fun openReleaseInBrowser(context: Context, release: GitHubReleaseInfo): Boolean {
        val safeUrl = release.preferredDownloadUrl.takeIf {
            it.startsWith("https://github.com/") || it.startsWith("https://objects.githubusercontent.com/")
        } ?: RELEASES_WEB_URL
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
