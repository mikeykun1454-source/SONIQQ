package com.soniq.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soniq.music.domain.model.ProviderResult
import com.soniq.music.domain.model.SearchResults
import com.soniq.music.domain.repository.MusicRepository
import com.soniq.music.domain.repository.PlaylistRepository
import com.soniq.music.domain.repository.SettingsRepository
import com.soniq.music.domain.repository.StreamingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val streamingRepository: StreamingRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _results = MutableStateFlow(SearchResults(""))
    val results: StateFlow<SearchResults> = _results.asStateFlow()

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    val searchHistory: StateFlow<List<String>> = musicRepository.observeSearchHistory(12)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            _query
                .debounce(280)
                .distinctUntilChanged()
                .collect { q ->
                    runLocalSearch(q)
                }
        }
    }

    fun updateQuery(newQuery: String) {
        _query.value = newQuery
    }

    fun submitSearch(rawQuery: String = _query.value) {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return
        _query.value = clean
        viewModelScope.launch {
            musicRepository.addSearchQuery(clean)
            runLocalSearch(clean)
            runOnlineSearch(clean)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            musicRepository.clearSearchHistory()
        }
    }

    private suspend fun runLocalSearch(rawQuery: String) {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) {
            _results.value = SearchResults("")
            return
        }
        val allTracks = musicRepository.observeAllLocalTracks().first()
        val playlists = playlistRepository.observePlaylists().first()
        val excluded = musicRepository.observeExcludedFolders().first().toSet()

        val tracks = allTracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.genre.lowercase().contains(q) ||
                it.folderName.lowercase().contains(q)
        }
        val albums = musicRepository.deriveAlbums(allTracks).filter {
            it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
        val artists = musicRepository.deriveArtists(allTracks).filter {
            it.name.lowercase().contains(q)
        }
        val genres = musicRepository.deriveGenres(allTracks).filter {
            it.name.lowercase().contains(q)
        }
        val folders = musicRepository.deriveFolders(allTracks, excluded).filter {
            it.name.lowercase().contains(q) || it.path.lowercase().contains(q)
        }
        val matchingPlaylists = playlists.filter {
            it.name.lowercase().contains(q) || it.description.lowercase().contains(q)
        }

        _results.value = _results.value.copy(
            query = rawQuery,
            localTracks = tracks,
            localAlbums = albums,
            localArtists = artists,
            localGenres = genres,
            localFolders = folders,
            matchingPlaylists = matchingPlaylists
        )
    }

    private suspend fun runOnlineSearch(rawQuery: String) {
        _isSearchingOnline.value = true
        val providerId = settingsRepository.preferences.first().activeProviderId
        when (val result = streamingRepository.search(providerId, rawQuery)) {
            is ProviderResult.Success -> {
                _results.value = _results.value.copy(
                    onlineTracks = result.data,
                    onlineError = result.notice
                )
            }
            is ProviderResult.NeedsSetup -> {
                _results.value = _results.value.copy(
                    onlineTracks = emptyList(),
                    onlineError = result.message
                )
            }
            is ProviderResult.Error -> {
                _results.value = _results.value.copy(
                    onlineTracks = emptyList(),
                    onlineError = result.message
                )
            }
        }
        _isSearchingOnline.value = false
    }
}
