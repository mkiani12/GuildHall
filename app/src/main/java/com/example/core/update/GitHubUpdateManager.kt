package com.example.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Represents an individual release asset returned by GitHub REST API v3 (`/releases/latest`).
 */
data class GitHubReleaseAsset(
    val name: String,
    val contentType: String,
    val sizeBytes: Long,
    val downloadUrl: String,
)

/**
 * Metadata parsed from the GitHub API v3 Latest Release response for `mkiani12/GuildHall`.
 */
data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkAssetName: String?,
    val publishedAt: String,
    val assets: List<GitHubReleaseAsset> = emptyList(),
) {
    /** Direct APK asset download link when published, falling back to the GitHub release page. */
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

@JsonClass(generateAdapter = true)
internal data class GitHubReleaseApiDto(
    @Json(name = "tag_name") val tagName: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "body") val body: String? = null,
    @Json(name = "html_url") val htmlUrl: String? = null,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "assets") val assets: List<GitHubReleaseAssetApiDto>? = null,
)

@JsonClass(generateAdapter = true)
internal data class GitHubReleaseAssetApiDto(
    @Json(name = "name") val name: String? = null,
    @Json(name = "content_type") val contentType: String? = null,
    @Json(name = "size") val size: Long? = null,
    @Json(name = "browser_download_url") val browserDownloadUrl: String? = null,
)

/**
 * OkHttp-powered GitHub API v3 update manager for https://github.com/mkiani12/GuildHall.
 * Fetches `/repos/mkiani12/GuildHall/releases/latest`, inspects release assets (preferring `.apk`),
 * compares semantic versions, and opens the verified GitHub download URL in the browser when
 * the user approves.
 */
class GitHubUpdateManager(
    private val httpClient: OkHttpClient = defaultClient(),
    private val latestReleaseUrl: String = LATEST_RELEASE_API_URL,
) {

    /**
     * Queries GitHub API v3 for the latest release and compares it against [currentVersion].
     */
    suspend fun checkForUpdates(currentVersion: String): UpdateCheckState = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(latestReleaseUrl)
                .get()
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", GITHUB_API_VERSION)
                .header("User-Agent", "GuildHall-Android/$currentVersion")
                .build()

            httpClient.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> {
                        val body = response.body?.string().orEmpty()
                        val release = parseReleaseJson(body)
                            ?: return@withContext UpdateCheckState.Error("Invalid release payload from GitHub API.")
                        if (isNewerVersion(latestTag = release.tagName, currentVersion = currentVersion)) {
                            UpdateCheckState.UpdateAvailable(
                                release = release,
                                currentVersion = currentVersion,
                            )
                        } else {
                            UpdateCheckState.UpToDate(
                                currentVersion = currentVersion,
                                latestTag = release.tagName,
                            )
                        }
                    }
                    404 -> UpdateCheckState.NoReleasesYet(currentVersion = currentVersion)
                    403 -> UpdateCheckState.Error("GitHub API rate limit reached. Try again shortly.")
                    else -> UpdateCheckState.Error("GitHub API returned HTTP ${response.code}.")
                }
            }
        } catch (e: Exception) {
            UpdateCheckState.Error(e.message?.take(120) ?: "Unable to reach GitHub right now.")
        }
    }

    /**
     * Play-safe external browser launch for the approved GitHub release/APK URL.
     */
    fun openReleaseInBrowser(context: Context, release: GitHubReleaseInfo): Boolean =
        Companion.openReleaseInBrowser(context, release)

    companion object {
        const val REPO_OWNER = "mkiani12"
        const val REPO_NAME = "GuildHall"
        const val GITHUB_API_VERSION = "2022-11-28"
        const val REPO_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
        const val RELEASES_WEB_URL = "$REPO_WEB_URL/releases"
        const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

        private val moshi: Moshi by lazy { Moshi.Builder().build() }
        private val releaseAdapter by lazy { moshi.adapter(GitHubReleaseApiDto::class.java) }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()

        /**
         * Parses a GitHub API v3 `/releases/latest` JSON payload into [GitHubReleaseInfo].
         */
        fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? {
            return runCatching {
                val dto = releaseAdapter.fromJson(rawJson) ?: return null
                val tagName = dto.tagName?.trim().orEmpty()
                if (tagName.isBlank()) return null
                val releaseName = dto.name?.trim().orEmpty().ifBlank { tagName }
                val body = dto.body?.trim().orEmpty()
                val rawHtmlUrl = dto.htmlUrl?.trim().orEmpty()
                val htmlUrl = rawHtmlUrl.takeIf { isTrustedGitHubUrl(it) } ?: RELEASES_WEB_URL
                val publishedAt = dto.publishedAt?.trim().orEmpty()

                val parsedAssets = dto.assets.orEmpty().mapNotNull { assetDto ->
                    val name = assetDto.name?.trim().orEmpty()
                    val dlUrl = assetDto.browserDownloadUrl?.trim().orEmpty()
                    if (name.isNotBlank() && isTrustedGitHubUrl(dlUrl)) {
                        GitHubReleaseAsset(
                            name = name,
                            contentType = assetDto.contentType?.trim().orEmpty(),
                            sizeBytes = assetDto.size ?: 0L,
                            downloadUrl = dlUrl,
                        )
                    } else {
                        null
                    }
                }

                val apkAsset = parsedAssets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true) ||
                        it.contentType.equals("application/vnd.android.package-archive", ignoreCase = true)
                }

                GitHubReleaseInfo(
                    tagName = tagName,
                    releaseName = releaseName,
                    releaseNotes = body,
                    htmlUrl = htmlUrl,
                    apkDownloadUrl = apkAsset?.downloadUrl,
                    apkAssetName = apkAsset?.name,
                    publishedAt = publishedAt,
                    assets = parsedAssets,
                )
            }.getOrNull()
        }

        /**
         * Compares semantic version tags such as `v1.2.0` vs `1.0.0` or `v2.0.1` vs `2.0.1-rc1`.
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
         * Strictly validates that an external update or APK download URL uses HTTPS without embedded
         * credentials, matches an exact allowlisted GitHub host, and (for github.com) stays scoped
         * strictly to the `mkiani12/GuildHall` repository path.
         */
        fun isTrustedGitHubUrl(rawUrl: String): Boolean {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty() || trimmed.length > 2048 || '\\' in trimmed) return false
            val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            if (uri.userInfo != null) return false
            if (uri.port != -1 && uri.port != 443) return false
            val host = uri.host?.lowercase() ?: return false
            val path = uri.rawPath.orEmpty()
            if (path.contains("..")) return false
            return when (host) {
                "github.com" -> path.equals("/$REPO_OWNER/$REPO_NAME", ignoreCase = true) ||
                    path.startsWith("/$REPO_OWNER/$REPO_NAME/", ignoreCase = true)
                "objects.githubusercontent.com",
                "release-assets.githubusercontent.com",
                -> path.startsWith("/") && path.length > 1
                else -> false
            }
        }

        /**
         * Play-safe external browser launch for the chosen GitHub release/APK URL.
         */
        fun openReleaseInBrowser(context: Context, release: GitHubReleaseInfo): Boolean {
            val safeUrl = release.preferredDownloadUrl.takeIf { isTrustedGitHubUrl(it) }
                ?: RELEASES_WEB_URL
            return runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
    }
}
