package com.example

import com.example.core.audio.GuildMusicTrack
import com.example.core.audio.GuildSoundManager
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.PersianStrings
import com.example.core.multiplayer.nearby.NearbyConnectionsManager
import com.example.core.multiplayer.nearby.NearbyTableBeacon
import com.example.core.multiplayer.nearby.NearbyWirePacket
import com.example.core.registry.GameCatalog
import com.example.core.update.GitHubUpdateManager
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.ui.RiskStringBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Security & UI/UX regression test suite covering:
 * 1. GitHub release & APK URL host/path allowlisting (prevents open redirects & spoofed download URLs).
 * 2. Nearby Connections payload byte ceilings and incoming peer wire packet sanitization.
 * 3. Bilingual Risk vs Chinatown Interactive Guide card routing (fixes Risk showing Chinatown copy).
 * 4. Risk contextual phase micro-hints across Reinforce, Attack, Occupy, and Fortify states.
 */
class SecurityAndUxRefactorTest {

    @Test
    fun gitHubUpdateUrlValidator_acceptsOfficialRepoAndAssetHostsOnly() {
        assertTrue(GitHubUpdateManager.isTrustedGitHubUrl("https://github.com/mkiani12/GuildHall/releases/tag/v1.5.0"))
        assertTrue(GitHubUpdateManager.isTrustedGitHubUrl("https://github.com/mkiani12/GuildHall/releases/download/v1.5.0/guildhall.apk"))
        assertTrue(GitHubUpdateManager.isTrustedGitHubUrl("https://objects.githubusercontent.com/github-production-release-asset/12345/app.apk"))
        assertTrue(GitHubUpdateManager.isTrustedGitHubUrl("https://release-assets.githubusercontent.com/github-production-release-asset/999/app.apk"))

        // Malicious / untrusted URLs MUST be rejected
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("http://github.com/mkiani12/GuildHall/releases"))
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("javascript:alert(1)"))
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("https://github.com.evil.example/mkiani12/GuildHall/releases"))
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("https://github.com@evil.example/mkiani12/GuildHall/releases"))
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("https://github.com/attacker/FakeGuildHall/releases/download/v2/evil.apk"))
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("https://evil.example/app.apk"))
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("https://github.com/mkiani12/GuildHall/../../attacker/repo"))
    }

    @Test
    fun gitHubParseReleaseJson_dropsUntrustedAssetAndSanitizesHtmlUrl() {
        val spoofedPayload = """
            {
              "tag_name": "v2.0.0",
              "name": "GuildHall 2.0",
              "body": "Release notes",
              "html_url": "https://evil.example/phish",
              "published_at": "2026-12-01T00:00:00Z",
              "assets": [
                {
                  "name": "guildhall-spoofed.apk",
                  "content_type": "application/vnd.android.package-archive",
                  "size": 12345,
                  "browser_download_url": "https://attacker.example/malware.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubUpdateManager.parseReleaseJson(spoofedPayload)
        assertNotNull(parsed)
        assertEquals(GitHubUpdateManager.RELEASES_WEB_URL, parsed!!.htmlUrl)
        assertNull(parsed.apkDownloadUrl)
        assertTrue(parsed.assets.isEmpty())
    }

    @Test
    fun nearbyPayloadLimitsAndSanitization_enforceBounds() {
        assertTrue(NearbyConnectionsManager.isAllowedPayloadSize(1024, isVoiceFrame = true))
        assertFalse(NearbyConnectionsManager.isAllowedPayloadSize(0, isVoiceFrame = true))
        assertFalse(NearbyConnectionsManager.isAllowedPayloadSize(NearbyConnectionsManager.MAX_VOICE_FRAME_BYTES + 1, isVoiceFrame = true))

        assertTrue(NearbyConnectionsManager.isAllowedPayloadSize(64 * 1024, isVoiceFrame = false))
        assertFalse(NearbyConnectionsManager.isAllowedPayloadSize(NearbyConnectionsManager.MAX_WIRE_PACKET_BYTES + 1, isVoiceFrame = false))

        val noisyPacket = NearbyWirePacket(
            type = "HELLO",
            senderName = "Bad|Peer\nName_" + "X".repeat(80),
            senderAvatarId = 999,
            noticeMessage = "Line1\r\nLine2 " + "A".repeat(300),
        )
        val clean = NearbyConnectionsManager.sanitizeIncomingPacket(noisyPacket)
        assertTrue((clean.senderName?.length ?: 0) <= NearbyConnectionsManager.MAX_PLAYER_NAME_LENGTH)
        val cleanName = requireNotNull(clean.senderName)
        assertFalse(cleanName.contains("|"))
        assertFalse(cleanName.contains("\n"))
        assertEquals(29, clean.senderAvatarId)
        assertTrue((clean.noticeMessage?.length ?: 0) <= NearbyConnectionsManager.MAX_NOTICE_LENGTH)

        val extracted = NearbyTableBeacon.extractDisplayName("GH2|risk_world|h1|abc123|L|Commander\nBravo")
        assertFalse(extracted.contains("\n"))
        assertTrue(extracted.startsWith("Commander"))
    }

    @Test
    fun tutorialCardCopy_routesRiskAndChinatownCorrectlyInBothLanguages() {
        val (riskBadgeEn, riskTitleEn, riskSubEn) = EnglishStrings.tutorialCardCopyFor(GameCatalog.RISK_ID)
        assertTrue(riskTitleEn.contains("Risk", ignoreCase = true))
        assertFalse(riskBadgeEn.contains("Chinatown", ignoreCase = true))
        assertFalse(riskTitleEn.contains("Chinatown", ignoreCase = true))
        assertFalse(riskSubEn.contains("Chinatown", ignoreCase = true))

        val (riskBadgeFa, riskTitleFa, riskSubFa) = PersianStrings.tutorialCardCopyFor(GameCatalog.RISK_ID)
        assertTrue(riskTitleFa.contains("ریسک"))
        assertFalse(riskBadgeFa.contains("چینی"))
        assertFalse(riskTitleFa.contains("چینی"))
        assertFalse(riskSubFa.contains("چینی"))

        val (_, ctTitleEn, _) = EnglishStrings.tutorialCardCopyFor(GameCatalog.CHINATOWN_ID)
        assertTrue(ctTitleEn.contains("Chinatown", ignoreCase = true))

        val (_, ctTitleFa, _) = PersianStrings.tutorialCardCopyFor(GameCatalog.CHINATOWN_ID)
        assertTrue(ctTitleFa.contains("محله چینی"))
    }

    @Test
    fun riskContextualMicroHint_adaptsToPhaseAndSelectionState() {
        val en = RiskStringBundle(isPersian = false)
        val fa = RiskStringBundle(isPersian = true)

        assertTrue(
            en.contextualMicroHint(
                phase = RiskPhase.REINFORCE,
                canLocalAct = true,
                mustTradeCards = true,
                hasOrigin = false,
                hasTarget = false,
                pendingArmies = 5,
            ).contains("5+ War Cards")
        )
        assertTrue(
            en.contextualMicroHint(
                phase = RiskPhase.ATTACK,
                canLocalAct = true,
                mustTradeCards = false,
                hasOrigin = true,
                hasTarget = false,
                pendingArmies = 0,
            ).contains("crimson", ignoreCase = true)
        )
        assertTrue(
            fa.contextualMicroHint(
                phase = RiskPhase.REINFORCE,
                canLocalAct = true,
                mustTradeCards = false,
                hasOrigin = false,
                hasTarget = false,
                pendingArmies = 4,
            ).contains("۴")
        )
    }

    @Test
    fun backgroundMusicDefaults_enableRelaxingTrackAt33PercentVolume() {
        // Unset preference defaults to active relaxing Track 1 ("Candlelit Lounge")
        assertEquals(GuildMusicTrack.TAVERN_LUTE, GuildMusicTrack.DEFAULT_TRACK)
        assertEquals(GuildMusicTrack.TAVERN_LUTE, GuildMusicTrack.fromKey(null))
        assertEquals(GuildMusicTrack.TAVERN_LUTE, GuildMusicTrack.fromKey(""))
        // Users can still explicitly silence the soundtrack
        assertEquals(GuildMusicTrack.OFF, GuildMusicTrack.fromKey("OFF"))
        assertEquals(GuildMusicTrack.CHINATOWN_MARKET, GuildMusicTrack.fromKey("CHINATOWN_MARKET"))
        // Default music volume is calibrated to a gentle 33%
        assertEquals(0.33f, GuildSoundManager.DEFAULT_MUSIC_VOLUME, 0.001f)
    }
}
