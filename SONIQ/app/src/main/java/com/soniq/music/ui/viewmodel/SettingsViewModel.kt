package com.soniq.music.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soniq.music.domain.model.AccentColorOption
import com.soniq.music.domain.model.AppLanguage
import com.soniq.music.domain.model.AppThemeMode
import com.soniq.music.domain.model.UserPreferences
import com.soniq.music.domain.repository.MusicRepository
import com.soniq.music.domain.repository.PlaylistRepository
import com.soniq.music.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = settingsRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val totalLibraryBytes: StateFlow<Long> = musicRepository.observeAllLocalTracks()
        .map { tracks -> tracks.sumOf { it.fileSizeBytes } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val totalTrackCount: StateFlow<Int> = musicRepository.observeAllLocalTracks()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) = update { it.copy(themeMode = mode) }
    fun setLanguage(language: AppLanguage) = update { it.copy(language = language) }
    fun setAccentOption(option: AccentColorOption) = update { it.copy(accentOption = option) }
    fun setReducedMotion(enabled: Boolean) = update { it.copy(reducedMotion = enabled) }
    fun setGlassIntensity(value: Float) = update { it.copy(glassIntensity = value.coerceIn(0.3f, 1.0f)) }
    fun setCrossfadeMs(ms: Int) = update { it.copy(crossfadeMs = ms.coerceIn(0, 12000)) }
    fun setGaplessPlayback(enabled: Boolean) = update { it.copy(gaplessPlayback = enabled) }
    fun setVolumeNormalization(enabled: Boolean) = update { it.copy(volumeNormalization = enabled) }
    fun setAutoScan(enabled: Boolean) = update { it.copy(autoScanOnLaunch = enabled) }
    fun setMinTrackDuration(sec: Int) = update { it.copy(minTrackDurationSec = sec.coerceIn(1, 120)) }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            playlistRepository.exportBackup(uri)
                .onSuccess { _backupStatus.value = it }
                .onFailure { _backupStatus.value = "Export failed: ${it.message}" }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            playlistRepository.importBackup(uri)
                .onSuccess { _backupStatus.value = it }
                .onFailure { _backupStatus.value = "Restore failed: ${it.message}" }
        }
    }

    fun clearBackupStatus() {
        _backupStatus.value = null
    }

    private fun update(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }
}
