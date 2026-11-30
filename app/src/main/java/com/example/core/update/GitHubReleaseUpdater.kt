package com.example.core.update

import android.content.Context

/**
 * Facade delegating to [GitHubUpdateManager] (OkHttp + GitHub API v3) for `mkiani12/GuildHall`.
 */
object GitHubReleaseUpdater {
    const val REPO_OWNER = GitHubUpdateManager.REPO_OWNER
    const val REPO_NAME = GitHubUpdateManager.REPO_NAME
    const val REPO_WEB_URL = GitHubUpdateManager.REPO_WEB_URL
    const val RELEASES_WEB_URL = GitHubUpdateManager.RELEASES_WEB_URL
    const val LATEST_RELEASE_API_URL = GitHubUpdateManager.LATEST_RELEASE_API_URL

    private val defaultManager: GitHubUpdateManager by lazy { GitHubUpdateManager() }

    suspend fun checkLatestRelease(
        currentVersion: String,
        endpointUrl: String = LATEST_RELEASE_API_URL,
    ): UpdateCheckState {
        val manager = if (endpointUrl == LATEST_RELEASE_API_URL) {
            defaultManager
        } else {
            GitHubUpdateManager(latestReleaseUrl = endpointUrl)
        }
        return manager.checkForUpdates(currentVersion)
    }

    fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? =
        GitHubUpdateManager.parseReleaseJson(rawJson)

    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean =
        GitHubUpdateManager.isNewerVersion(latestTag, currentVersion)

    fun openReleaseInBrowser(context: Context, release: GitHubReleaseInfo): Boolean =
        GitHubUpdateManager.openReleaseInBrowser(context, release)
}
