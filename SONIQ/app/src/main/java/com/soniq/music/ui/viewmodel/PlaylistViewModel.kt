package com.soniq.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soniq.music.domain.model.Playlist
import com.soniq.music.domain.model.PlaylistWithTracks
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.repository.MusicRepository
import com.soniq.music.domain.repository.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository
) : ViewModel() {

    val playlists: StateFlow<List<Playlist>> = playlistRepository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<Track>> = musicRepository.observeFavoriteTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAdded: StateFlow<List<Track>> = musicRepository.observeRecentlyAdded(30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mostPlayed: StateFlow<List<Track>> = musicRepository.observeMostPlayed(30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observePlaylist(playlistId: Long): Flow<PlaylistWithTracks?> =
        playlistRepository.observePlaylistWithTracks(playlistId)

    fun createPlaylist(name: String, description: String = "") {
        viewModelScope.launch {
            playlistRepository.createPlaylist(name, description)
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String, description: String = "") {
        viewModelScope.launch {
            playlistRepository.renamePlaylist(playlistId, newName, description)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
        }
    }

    fun removeTrack(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            playlistRepository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun moveTrack(playlistId: Long, currentTracks: List<Track>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in currentTracks.indices || toIndex !in currentTracks.indices) return
        val mutable = currentTracks.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        viewModelScope.launch {
            playlistRepository.reorderPlaylistTracks(playlistId, mutable.map { it.id })
        }
    }

    fun updateArtwork(playlistId: Long, artworkUri: String?) {
        viewModelScope.launch {
            playlistRepository.updatePlaylistArtwork(playlistId, artworkUri)
        }
    }
}
