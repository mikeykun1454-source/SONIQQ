package com.soniq.music.domain.model

import kotlinx.serialization.Serializable

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

enum class AppLanguage {
    SYSTEM,
    ENGLISH,
    BENGALI
}

enum class AccentColorOption {
    DYNAMIC,
    LAVENDER,
    BLUE,
    ROSE,
    EMERALD,
    AMBER
}

enum class SortOrder {
    TITLE_ASC,
    TITLE_DESC,
    ARTIST_ASC,
    ALBUM_ASC,
    DURATION_DESC,
    DATE_ADDED_DESC,
    PLAY_COUNT_DESC
}

data class EqBand(
    val index: Short,
    val centerFreqHz: Int,
    val minLevelMb: Short,
    val maxLevelMb: Short,
    val currentLevelMb: Short
)

@Serializable
data class EqPreset(
    val id: String,
    val name: String,
    val bandLevelsMb: List<Short>,
    val bassBoostStrength: Short = 0,
    val virtualizerStrength: Short = 0,
    val isCustom: Boolean = false
)

data class AudioOutputInfo(
    val deviceName: String,
    val outputType: String,
    val sampleRateHz: Int? = null
)

data class AudioEffectsState(
    val audioSessionId: Int = 0,
    val isEnabled: Boolean = false,
    val isEqualizerSupported: Boolean = false,
    val isBassBoostSupported: Boolean = false,
    val isVirtualizerSupported: Boolean = false,
    val isLoudnessSupported: Boolean = false,
    val isVisualizerSupported: Boolean = false,
    val isVisualizerPermissionGranted: Boolean = false,
    val bands: List<EqBand> = emptyList(),
    val bassBoostStrength: Short = 0,
    val virtualizerStrength: Short = 0,
    val loudnessGainMb: Int = 0,
    val activePresetName: String = "Normal",
    val customPresets: List<EqPreset> = emptyList(),
    val waveformBytes: List<Float> = emptyList(),
    val outputInfo: AudioOutputInfo = AudioOutputInfo("Phone Speaker", "Built-in"),
    val statusMessage: String? = null
)

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val accentOption: AccentColorOption = AccentColorOption.DYNAMIC,
    val reducedMotion: Boolean = false,
    val glassIntensity: Float = 0.85f,
    val playbackSpeed: Float = 1.0f,
    val crossfadeMs: Int = 0,
    val gaplessPlayback: Boolean = true,
    val volumeNormalization: Boolean = false,
    val autoScanOnLaunch: Boolean = true,
    val minTrackDurationSec: Int = 10,
    val activeProviderId: String = "audius_open",
    val lastTrackId: String? = null,
    val lastPositionMs: Long = 0L,
    val visualizerEnabled: Boolean = false
)
