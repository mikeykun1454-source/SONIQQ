package com.soniq.music.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soniq.music.domain.model.PlaybackSnapshot
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.model.UserPreferences
import com.soniq.music.domain.repository.MusicRepository
import com.soniq.music.domain.repository.PlaylistRepository
import com.soniq.music.domain.repository.SettingsRepository
import com.soniq.music.permissions.AudioPermissionManager
import com.soniq.music.player.AlbumArtColorExtractor
import com.soniq.music.player.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val settingsRepository: SettingsRepository,
    private val playerController: PlayerController,
    private val colorExtractor: AlbumArtColorExtractor
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = settingsRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val playbackState: StateFlow<PlaybackSnapshot> = playerController.state

    val playlists = playlistRepository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _hasAudioPermission = MutableStateFlow(AudioPermissionManager.hasAudioPermission(context))
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanStatusMessage = MutableStateFlow<String?>(null)
    val scanStatusMessage: StateFlow<String?> = _scanStatusMessage.asStateFlow()

    private val _dynamicAccentColor = MutableStateFlow<Color?>(null)
    val dynamicAccentColor: StateFlow<Color?> = _dynamicAccentColor.asStateFlow()

    init {
        playerController.connect()

        viewModelScope.launch {
            preferences.collect { prefs ->
                playerController.setCrossfadeDuration(prefs.crossfadeMs)
                playerController.setVolumeNormalization(prefs.volumeNormalization)
                playerController.setPlaybackSpeed(prefs.playbackSpeed)
            }
        }

        viewModelScope.launch {
            playbackState
                .map { it.currentTrack?.artworkUri }
                .distinctUntilChanged()
                .collect { artUri ->
                    _dynamicAccentColor.value = colorExtractor.extractAccentColor(artUri)
                }
        }

        viewModelScope.launch {
            if (_hasAudioPermission.value && preferences.first().autoScanOnLaunch) {
                scanLibrary()
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _hasAudioPermission.value = granted || AudioPermissionManager.hasAudioPermission(context)
        if (_hasAudioPermission.value) {
            scanLibrary()
        }
    }

    fun refreshPermissionState() {
        _hasAudioPermission.value = AudioPermissionManager.hasAudioPermission(context)
    }

    fun scanLibrary() {
        if (!AudioPermissionManager.hasAudioPermission(context)) {
            _hasAudioPermission.value = false
            return
        }
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            _scanStatusMessage.value = null
            val minDuration = preferences.value.minTrackDurationSec
            musicRepository.scanDeviceMusic(minDuration)
                .onSuccess { count ->
                    _scanStatusMessage.value = "Indexed $count audio tracks."
                }
                .onFailure { err ->
                    _scanStatusMessage.value = "Scan failed: ${err.message ?: "Unknown error"}"
                }
            _isScanning.value = false
        }
    }

    fun clearScanMessage() {
        _scanStatusMessage.value = null
    }

    fun playTrack(track: Track, queue: List<Track> = listOf(track)) =
        playerController.playTrack(track, queue)

    fun playNext(track: Track) = playerController.playNext(track)
    fun addToQueue(track: Track) = playerController.addToQueue(track)
    fun removeFromQueue(index: Int) = playerController.removeFromQueue(index)
    fun moveQueueItem(from: Int, to: Int) = playerController.moveQueueItem(from, to)
    fun jumpToQueueIndex(index: Int) = playerController.jumpToQueueIndex(index)
    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun next() = playerController.next()
    fun previous() = playerController.previous()
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeatMode() = playerController.cycleRepeatMode()
    fun startSleepTimer(minutes: Int) = playerController.startSleepTimer(minutes)
    fun cancelSleepTimer() = playerController.cancelSleepTimer()
    fun clearPlaybackError() = playerController.clearError()

    fun setPlaybackSpeed(speed: Float) {
        playerController.setPlaybackSpeed(speed)
        viewModelScope.launch {
            settingsRepository.update { it.copy(playbackSpeed = speed) }
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            musicRepository.toggleFavorite(track)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            playlistRepository.addTrackToPlaylist(playlistId, track)
        }
    }

    fun createPlaylistAndAdd(name: String, track: Track?) {
        viewModelScope.launch {
            val newId = playlistRepository.createPlaylist(name)
            if (track != null) {
                playlistRepository.addTrackToPlaylist(newId, track)
            }
        }
    }

    fun shareTrack(ctx: Context, track: Track) {
        val shareText = buildString {
            append("${track.title} — ${track.artist}")
            if (track.album.isNotBlank()) append(" (${track.album})")
            if (track.contentUri.startsWith("https://")) {
                append("\n${track.contentUri}")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, track.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        ctx.startActivity(Intent.createChooser(intent, "Share Track"))
    }
}
