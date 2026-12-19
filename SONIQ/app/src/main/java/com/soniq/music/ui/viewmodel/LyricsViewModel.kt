package com.soniq.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soniq.music.domain.model.LyricsData
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.repository.LyricsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LyricsViewModel @Inject constructor(
    private val lyricsRepository: LyricsRepository
) : ViewModel() {

    private val _lyrics = MutableStateFlow<LyricsData?>(null)
    val lyrics: StateFlow<LyricsData?> = _lyrics.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun loadForTrack(track: Track) {
        viewModelScope.launch {
            _isLoading.value = true
            _statusMessage.value = null
            _lyrics.value = lyricsRepository.getLyrics(track)
            _isLoading.value = false
        }
    }

    fun lookupOnline(track: Track) {
        viewModelScope.launch {
            _isLoading.value = true
            _statusMessage.value = null
            lyricsRepository.lookupAuthorizedLyrics(track)
                .onSuccess { found ->
                    _lyrics.value = found
                    _statusMessage.value = if (found != null) {
                        "Lyrics loaded from LRCLIB."
                    } else {
                        "No lyrics found on LRCLIB for this track."
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = "Lookup failed: ${err.message ?: "Network error"}"
                }
            _isLoading.value = false
        }
    }

    fun saveLyrics(track: Track, text: String) {
        viewModelScope.launch {
            lyricsRepository.saveUserLyrics(track.id, text, "User")
            _lyrics.value = lyricsRepository.getLyrics(track)
            _statusMessage.value = "Lyrics saved locally."
        }
    }

    fun deleteLyrics(trackId: String) {
        viewModelScope.launch {
            lyricsRepository.deleteLyrics(trackId)
            _lyrics.value = null
            _statusMessage.value = "Lyrics removed."
        }
    }
}
