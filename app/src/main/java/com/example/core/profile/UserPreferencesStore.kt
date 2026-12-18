package com.example.core.profile

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.achievements.LocalAchievementState
import com.example.core.audio.GuildMusicTrack
import com.example.core.audio.GuildSoundManager
import com.example.core.i18n.AppLanguage
import com.example.core.missions.DailyMissionProgress
import com.example.core.missions.DailyMissionsState
import com.example.core.theme.AppThemeMode
import com.example.core.voice.WalkieUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "chinatown_prefs")

class UserPreferencesStore(private val context: Context) {

    companion object {
        private val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        private val KEY_AVATAR_ID = intPreferencesKey("avatar_id")
        private val KEY_PROFILE_FRAME_ID = stringPreferencesKey("profile_frame_id")
        private val KEY_PROFILE_TITLE_ID = stringPreferencesKey("profile_title_id")
        private val KEY_DEVICE_PLAYER_ID = stringPreferencesKey("nearby_device_player_id")
        private val KEY_LANGUAGE = stringPreferencesKey("app_language")
        private val KEY_TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val KEY_MUSIC_TRACK = stringPreferencesKey("music_track")
        private val KEY_MUSIC_VOLUME = floatPreferencesKey("music_volume")
        private val KEY_WALKIE_VOICE_VOLUME = floatPreferencesKey("walkie_voice_volume")
        private val KEY_WALKIE_MIC_BOOST = floatPreferencesKey("walkie_mic_boost")
        private val KEY_WALKIE_NOISE_CANCEL = booleanPreferencesKey("walkie_noise_cancel_enabled")
        private val KEY_SKIPPED_UPDATE_TAG = stringPreferencesKey("skipped_update_tag")
        private val KEY_THEME_MODE = stringPreferencesKey("app_theme_mode")
        private val KEY_DOW_ANIMATIONS_ENABLED = booleanPreferencesKey("dow_animations_enabled")
        private val KEY_RISK_MAP_AUTO_ZOOM_ENABLED = booleanPreferencesKey("risk_map_auto_zoom_enabled")
        private val KEY_RISK_MAP_RIVAL_DICE_ENABLED = booleanPreferencesKey("risk_map_rival_dice_enabled")
        private val KEY_RISK_MAP_OWNER_FLAGS_ENABLED = booleanPreferencesKey("risk_map_owner_flags_enabled")

        // Local Achievement Tracker keys
        private val KEY_ACHIEVEMENTS_UNLOCKED = stringSetPreferencesKey("achievements_unlocked_ids")
        private val KEY_ACHIEVEMENTS_TIMESTAMPS = stringPreferencesKey("achievements_timestamps")
        private val KEY_STATS_MATCHES = intPreferencesKey("stats_matches_completed")
        private val KEY_STATS_WINS = intPreferencesKey("stats_total_wins")
        private val KEY_STATS_DEALS = intPreferencesKey("stats_total_deals")
        private val KEY_STATS_CASH_SPENT = intPreferencesKey("stats_total_cash_spent")
        private val KEY_STATS_MONOPOLIES = intPreferencesKey("stats_total_monopolies")

        // Daily Missions & Guild Coins wallet keys
        private val KEY_MISSIONS_DAY_KEY = stringPreferencesKey("daily_missions_day_key")
        private val KEY_MISSIONS_REROLL_COUNT = intPreferencesKey("daily_missions_reroll_count")
        private val KEY_MISSIONS_LIST = stringPreferencesKey("daily_missions_list_encoded")
        private val KEY_MISSIONS_GUILD_COINS = intPreferencesKey("daily_missions_guild_coins")
        private val KEY_MISSIONS_TOTAL_COMPLETED = intPreferencesKey("daily_missions_total_completed")
        private val KEY_MISSIONS_DAILY_BONUS_CLAIMED = booleanPreferencesKey("daily_missions_bonus_claimed")
        private val KEY_MISSIONS_STREAK_DAYS = intPreferencesKey("daily_missions_streak_days")
        private val KEY_MISSIONS_LAST_COMPLETED_DAY = stringPreferencesKey("daily_missions_last_completed_day")
    }

    /**
     * Returns a stable, persistent per-install player ID used across Nearby Local Wi-Fi & Bluetooth
     * games so reconnecting after a disconnect or app restart always maps back to the same seat.
     */
    suspend fun getOrCreateDevicePlayerId(): String {
        val existing = context.dataStore.data.first()[KEY_DEVICE_PLAYER_ID]?.trim()
        if (!existing.isNullOrBlank()) return existing
        val generated = "gh_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        var resolved = generated
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_DEVICE_PLAYER_ID]?.trim()
            if (!current.isNullOrBlank()) {
                resolved = current
            } else {
                prefs[KEY_DEVICE_PLAYER_ID] = generated
                resolved = generated
            }
        }
        return resolved
    }

    val displayName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_DISPLAY_NAME] ?: "Guild Player"
    }

    val avatarId: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[KEY_AVATAR_ID] ?: 0).coerceIn(0, 29)
    }

    val profileFrameId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_PROFILE_FRAME_ID] ?: GuildProfileFrame.CLASSIC_BRASS.id
    }

    val profileTitleId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_PROFILE_TITLE_ID] ?: GuildProfileTitle.GUILD_INITIATE.id
    }

    val appLanguage: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromKey(prefs[KEY_LANGUAGE])
    }

    val tutorialCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_TUTORIAL_COMPLETED] ?: false
    }

    val soundEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SOUND_ENABLED] ?: true
    }

    val hapticsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_HAPTICS_ENABLED] ?: true
    }

    val musicTrack: Flow<GuildMusicTrack> = context.dataStore.data.map { prefs ->
        GuildMusicTrack.fromKey(prefs[KEY_MUSIC_TRACK])
    }

    val musicVolume: Flow<Float> = context.dataStore.data.map { prefs ->
        (prefs[KEY_MUSIC_VOLUME] ?: GuildSoundManager.DEFAULT_MUSIC_VOLUME).coerceIn(0f, 1f)
    }

    val walkieVoiceVolume: Flow<Float> = context.dataStore.data.map { prefs ->
        (prefs[KEY_WALKIE_VOICE_VOLUME] ?: WalkieUiState.DEFAULT_VOICE_VOLUME)
            .coerceIn(WalkieUiState.MIN_VOICE_VOLUME, WalkieUiState.MAX_VOICE_VOLUME)
    }

    val walkieMicBoost: Flow<Float> = context.dataStore.data.map { prefs ->
        (prefs[KEY_WALKIE_MIC_BOOST] ?: WalkieUiState.DEFAULT_MIC_BOOST)
            .coerceIn(WalkieUiState.MIN_MIC_BOOST, WalkieUiState.MAX_MIC_BOOST)
    }

    val walkieNoiseCancelEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_WALKIE_NOISE_CANCEL] ?: WalkieUiState.DEFAULT_NOISE_CANCEL_ENABLED
    }

    val skippedUpdateTag: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SKIPPED_UPDATE_TAG].orEmpty()
    }

    val themeMode: Flow<AppThemeMode> = context.dataStore.data.map { prefs ->
        AppThemeMode.fromKey(prefs[KEY_THEME_MODE])
    }

    val dowAnimationsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DOW_ANIMATIONS_ENABLED] ?: true
    }

    val riskMapAutoZoomEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_RISK_MAP_AUTO_ZOOM_ENABLED] ?: true
    }

    val riskShowOtherPlayersDiceRolls: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_RISK_MAP_RIVAL_DICE_ENABLED] ?: true
    }

    val riskShowOwnerFlagsLayer: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_RISK_MAP_OWNER_FLAGS_ENABLED] ?: true
    }

    val achievementState: Flow<LocalAchievementState> = context.dataStore.data.map { prefs ->
        val rawTimestamps = prefs[KEY_ACHIEVEMENTS_TIMESTAMPS].orEmpty()
        val parsedTimestamps = rawTimestamps
            .split(";")
            .mapNotNull { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) {
                    val ts = parts[1].toLongOrNull() ?: return@mapNotNull null
                    parts[0] to ts
                } else null
            }
            .toMap()

        LocalAchievementState(
            unlockedIds = prefs[KEY_ACHIEVEMENTS_UNLOCKED] ?: emptySet(),
            unlockedAtEpochMs = parsedTimestamps,
            matchesCompleted = prefs[KEY_STATS_MATCHES] ?: 0,
            totalWins = prefs[KEY_STATS_WINS] ?: 0,
            totalDealsClosed = prefs[KEY_STATS_DEALS] ?: 0,
            totalCashSpent = prefs[KEY_STATS_CASH_SPENT] ?: 0,
            totalMonopoliesBuilt = prefs[KEY_STATS_MONOPOLIES] ?: 0,
        )
    }

    val dailyMissionsState: Flow<DailyMissionsState> = context.dataStore.data.map { prefs ->
        val rawList = prefs[KEY_MISSIONS_LIST].orEmpty()
        val parsedMissions = rawList
            .split(";")
            .mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size == 3 && parts[0].isNotBlank()) {
                    DailyMissionProgress(
                        templateId = parts[0],
                        progress = parts[1].toIntOrNull() ?: 0,
                        claimed = parts[2] == "1",
                    )
                } else null
            }
        DailyMissionsState(
            dayKey = prefs[KEY_MISSIONS_DAY_KEY].orEmpty(),
            rerollCount = prefs[KEY_MISSIONS_REROLL_COUNT] ?: 0,
            missions = parsedMissions,
            guildCoins = prefs[KEY_MISSIONS_GUILD_COINS] ?: 0,
            totalMissionsCompleted = prefs[KEY_MISSIONS_TOTAL_COMPLETED] ?: 0,
            dailyBonusClaimed = prefs[KEY_MISSIONS_DAILY_BONUS_CLAIMED] ?: false,
            streakDays = prefs[KEY_MISSIONS_STREAK_DAYS] ?: 0,
            lastCompletedDayKey = prefs[KEY_MISSIONS_LAST_COMPLETED_DAY].orEmpty(),
        )
    }

    suspend fun saveDisplayName(name: String) {
        val clean = name.trim().take(24)
        if (clean.isNotEmpty()) {
            context.dataStore.edit { prefs ->
                prefs[KEY_DISPLAY_NAME] = clean
            }
        }
    }

    suspend fun saveAvatarId(avatarId: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AVATAR_ID] = avatarId.coerceIn(0, 29)
        }
    }

    suspend fun saveProfileFrameId(frameId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PROFILE_FRAME_ID] = GuildProfileFrame.fromId(frameId).id
        }
    }

    suspend fun saveProfileTitleId(titleId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PROFILE_TITLE_ID] = GuildProfileTitle.fromId(titleId).id
        }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.storageKey
        }
    }

    suspend fun setTutorialCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TUTORIAL_COMPLETED] = completed
        }
    }

    suspend fun saveSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SOUND_ENABLED] = enabled
        }
    }

    suspend fun saveHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun saveMusicTrack(track: GuildMusicTrack) {
        context.dataStore.edit { prefs ->
            prefs[KEY_MUSIC_TRACK] = track.storageKey
        }
    }

    suspend fun saveMusicVolume(volume: Float) {
        context.dataStore.edit { prefs ->
            prefs[KEY_MUSIC_VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun saveWalkieVoiceVolume(volume: Float) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WALKIE_VOICE_VOLUME] = volume.coerceIn(WalkieUiState.MIN_VOICE_VOLUME, WalkieUiState.MAX_VOICE_VOLUME)
        }
    }

    suspend fun saveWalkieMicBoost(boost: Float) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WALKIE_MIC_BOOST] = boost.coerceIn(WalkieUiState.MIN_MIC_BOOST, WalkieUiState.MAX_MIC_BOOST)
        }
    }

    suspend fun saveWalkieNoiseCancelEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WALKIE_NOISE_CANCEL] = enabled
        }
    }

    suspend fun saveSkippedUpdateTag(tag: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SKIPPED_UPDATE_TAG] = tag.trim()
        }
    }

    suspend fun saveThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageKey
        }
    }

    suspend fun saveDowAnimationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DOW_ANIMATIONS_ENABLED] = enabled
        }
    }

    suspend fun saveRiskMapAutoZoomEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_RISK_MAP_AUTO_ZOOM_ENABLED] = enabled
        }
    }

    suspend fun saveRiskShowOtherPlayersDiceRolls(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_RISK_MAP_RIVAL_DICE_ENABLED] = enabled
        }
    }

    suspend fun saveRiskShowOwnerFlagsLayer(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_RISK_MAP_OWNER_FLAGS_ENABLED] = enabled
        }
    }

    suspend fun saveAchievementState(state: LocalAchievementState) {
        val encodedTimestamps = state.unlockedAtEpochMs.entries
            .joinToString(";") { (k, v) -> "$k=$v" }
        context.dataStore.edit { prefs ->
            prefs[KEY_ACHIEVEMENTS_UNLOCKED] = state.unlockedIds
            prefs[KEY_ACHIEVEMENTS_TIMESTAMPS] = encodedTimestamps
            prefs[KEY_STATS_MATCHES] = state.matchesCompleted
            prefs[KEY_STATS_WINS] = state.totalWins
            prefs[KEY_STATS_DEALS] = state.totalDealsClosed
            prefs[KEY_STATS_CASH_SPENT] = state.totalCashSpent
            prefs[KEY_STATS_MONOPOLIES] = state.totalMonopoliesBuilt
        }
    }

    suspend fun saveDailyMissionsState(state: DailyMissionsState) {
        val encodedList = state.missions.joinToString(";") { m ->
            "${m.templateId}|${m.progress}|${if (m.claimed) "1" else "0"}"
        }
        context.dataStore.edit { prefs ->
            prefs[KEY_MISSIONS_DAY_KEY] = state.dayKey
            prefs[KEY_MISSIONS_REROLL_COUNT] = state.rerollCount
            prefs[KEY_MISSIONS_LIST] = encodedList
            prefs[KEY_MISSIONS_GUILD_COINS] = state.guildCoins
            prefs[KEY_MISSIONS_TOTAL_COMPLETED] = state.totalMissionsCompleted
            prefs[KEY_MISSIONS_DAILY_BONUS_CLAIMED] = state.dailyBonusClaimed
            prefs[KEY_MISSIONS_STREAK_DAYS] = state.streakDays
            prefs[KEY_MISSIONS_LAST_COMPLETED_DAY] = state.lastCompletedDayKey
        }
    }
}
