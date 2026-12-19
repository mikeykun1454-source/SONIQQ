package com.soniq.music.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.soniq.music.domain.model.AccentColorOption
import com.soniq.music.domain.model.AppLanguage
import com.soniq.music.domain.model.AppThemeMode
import com.soniq.music.domain.model.UserPreferences
import com.soniq.music.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.soniqDataStore: DataStore<Preferences> by preferencesDataStore(name = "soniq_settings")

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) : SettingsRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val ACCENT_OPTION = stringPreferencesKey("accent_option")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val CROSSFADE_MS = intPreferencesKey("crossfade_ms")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val VOLUME_NORMALIZATION = booleanPreferencesKey("volume_normalization")
        val AUTO_SCAN_ON_LAUNCH = booleanPreferencesKey("auto_scan_on_launch")
        val MIN_TRACK_DURATION_SEC = intPreferencesKey("min_track_duration_sec")
        val ACTIVE_PROVIDER_ID = stringPreferencesKey("active_provider_id")
        val LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val VISUALIZER_ENABLED = booleanPreferencesKey("visualizer_enabled")
    }

    override val preferences: Flow<UserPreferences> = context.soniqDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { p ->
            UserPreferences(
                themeMode = p[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                    ?: AppThemeMode.DARK,
                language = p[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                    ?: AppLanguage.ENGLISH,
                accentOption = p[Keys.ACCENT_OPTION]?.let { runCatching { AccentColorOption.valueOf(it) }.getOrNull() }
                    ?: AccentColorOption.DYNAMIC,
                reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
                glassIntensity = (p[Keys.GLASS_INTENSITY] ?: 0.85f).coerceIn(0.3f, 1.0f),
                playbackSpeed = (p[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
                crossfadeMs = (p[Keys.CROSSFADE_MS] ?: 0).coerceIn(0, 12000),
                gaplessPlayback = p[Keys.GAPLESS_PLAYBACK] ?: true,
                volumeNormalization = p[Keys.VOLUME_NORMALIZATION] ?: false,
                autoScanOnLaunch = p[Keys.AUTO_SCAN_ON_LAUNCH] ?: true,
                minTrackDurationSec = (p[Keys.MIN_TRACK_DURATION_SEC] ?: 10).coerceIn(1, 120),
                activeProviderId = p[Keys.ACTIVE_PROVIDER_ID] ?: "audius_open",
                lastTrackId = p[Keys.LAST_TRACK_ID],
                lastPositionMs = p[Keys.LAST_POSITION_MS] ?: 0L,
                visualizerEnabled = p[Keys.VISUALIZER_ENABLED] ?: false
            )
        }

    override suspend fun update(transform: (UserPreferences) -> UserPreferences) {
        context.soniqDataStore.edit { p ->
            val current = UserPreferences(
                themeMode = p[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                    ?: AppThemeMode.DARK,
                language = p[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                    ?: AppLanguage.ENGLISH,
                accentOption = p[Keys.ACCENT_OPTION]?.let { runCatching { AccentColorOption.valueOf(it) }.getOrNull() }
                    ?: AccentColorOption.DYNAMIC,
                reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
                glassIntensity = p[Keys.GLASS_INTENSITY] ?: 0.85f,
                playbackSpeed = p[Keys.PLAYBACK_SPEED] ?: 1.0f,
                crossfadeMs = p[Keys.CROSSFADE_MS] ?: 0,
                gaplessPlayback = p[Keys.GAPLESS_PLAYBACK] ?: true,
                volumeNormalization = p[Keys.VOLUME_NORMALIZATION] ?: false,
                autoScanOnLaunch = p[Keys.AUTO_SCAN_ON_LAUNCH] ?: true,
                minTrackDurationSec = p[Keys.MIN_TRACK_DURATION_SEC] ?: 10,
                activeProviderId = p[Keys.ACTIVE_PROVIDER_ID] ?: "audius_open",
                lastTrackId = p[Keys.LAST_TRACK_ID],
                lastPositionMs = p[Keys.LAST_POSITION_MS] ?: 0L,
                visualizerEnabled = p[Keys.VISUALIZER_ENABLED] ?: false
            )
            val next = transform(current)
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.LANGUAGE] = next.language.name
            p[Keys.ACCENT_OPTION] = next.accentOption.name
            p[Keys.REDUCED_MOTION] = next.reducedMotion
            p[Keys.GLASS_INTENSITY] = next.glassIntensity
            p[Keys.PLAYBACK_SPEED] = next.playbackSpeed
            p[Keys.CROSSFADE_MS] = next.crossfadeMs
            p[Keys.GAPLESS_PLAYBACK] = next.gaplessPlayback
            p[Keys.VOLUME_NORMALIZATION] = next.volumeNormalization
            p[Keys.AUTO_SCAN_ON_LAUNCH] = next.autoScanOnLaunch
            p[Keys.MIN_TRACK_DURATION_SEC] = next.minTrackDurationSec
            p[Keys.ACTIVE_PROVIDER_ID] = next.activeProviderId
            if (next.lastTrackId != null) p[Keys.LAST_TRACK_ID] = next.lastTrackId
            p[Keys.LAST_POSITION_MS] = next.lastPositionMs
            p[Keys.VISUALIZER_ENABLED] = next.visualizerEnabled
        }
    }

    override suspend fun setLastPlayed(trackId: String, positionMs: Long) {
        context.soniqDataStore.edit { p ->
            p[Keys.LAST_TRACK_ID] = trackId
            p[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
        }
    }
}
