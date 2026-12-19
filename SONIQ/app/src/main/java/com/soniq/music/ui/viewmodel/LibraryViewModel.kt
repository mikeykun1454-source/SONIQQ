package com.soniq.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soniq.music.domain.model.Album
import com.soniq.music.domain.model.Artist
import com.soniq.music.domain.model.FolderInfo
import com.soniq.music.domain.model.Genre
import com.soniq.music.domain.model.SortOrder
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LibraryTab {
    SONGS, ALBUMS, ARTISTS, GENRES, FOLDERS, FAVORITES, RECENTLY_PLAYED, RECENTLY_ADDED, MOST_PLAYED
}

data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.SONGS,
    val sortOrder: SortOrder = SortOrder.TITLE_ASC,
    val filterQuery: String = "",
    val tracks: List<Track> = emptyList(),
    val favoriteTracks: List<Track> = emptyList(),
    val recentlyPlayed: List<Track> = emptyList(),
    val recentlyAdded: List<Track> = emptyList(),
    val mostPlayed: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val folders: List<FolderInfo> = emptyList(),
    val duplicates: List<List<Track>> = emptyList()
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val musicRepository: MusicRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(LibraryTab.SONGS)
    private val _sortOrder = MutableStateFlow(SortOrder.TITLE_ASC)
    private val _filterQuery = MutableStateFlow("")
    private val _duplicates = MutableStateFlow<List<List<Track>>>(emptyList())
    val duplicates: StateFlow<List<List<Track>>> = _duplicates.asStateFlow()

    val uiState: StateFlow<LibraryUiState> = combine(
        musicRepository.observeAllLocalTracks(),
        musicRepository.observeFavoriteTracks(),
        musicRepository.observeRecentlyPlayed(50),
        musicRepository.observeRecentlyAdded(50),
        musicRepository.observeMostPlayed(50),
        musicRepository.observeExcludedFolders(),
        _selectedTab,
        _sortOrder,
        _filterQuery
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allTracks = values[0] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val favorites = values[1] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val recentPlayed = values[2] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val recentAdded = values[3] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val mostPlayed = values[4] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val excluded = (values[5] as List<String>).toSet()
        val tab = values[6] as LibraryTab
        val sort = values[7] as SortOrder
        val query = values[8] as String

        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) allTracks else allTracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.genre.lowercase().contains(q)
        }

        val sorted = when (sort) {
            SortOrder.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
            SortOrder.TITLE_DESC -> filtered.sortedByDescending { it.title.lowercase() }
            SortOrder.ARTIST_ASC -> filtered.sortedBy { it.artist.lowercase() }
            SortOrder.ALBUM_ASC -> filtered.sortedBy { it.album.lowercase() }
            SortOrder.DURATION_DESC -> filtered.sortedByDescending { it.durationMs }
            SortOrder.DATE_ADDED_DESC -> filtered.sortedByDescending { it.dateAddedSec }
            SortOrder.PLAY_COUNT_DESC -> filtered.sortedByDescending { it.playCount }
        }

        LibraryUiState(
            selectedTab = tab,
            sortOrder = sort,
            filterQuery = query,
            tracks = sorted,
            favoriteTracks = favorites,
            recentlyPlayed = recentPlayed,
            recentlyAdded = recentAdded,
            mostPlayed = mostPlayed,
            albums = musicRepository.deriveAlbums(filtered),
            artists = musicRepository.deriveArtists(filtered),
            genres = musicRepository.deriveGenres(filtered),
            folders = musicRepository.deriveFolders(allTracks, excluded),
            duplicates = _duplicates.value
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun setFilterQuery(query: String) {
        _filterQuery.value = query
    }

    fun toggleFolderExclusion(folder: FolderInfo) {
        viewModelScope.launch {
            musicRepository.setFolderExcluded(folder.path, !folder.isExcluded)
        }
    }

    fun detectDuplicates() {
        viewModelScope.launch {
            _duplicates.value = musicRepository.findDuplicates()
        }
    }

    fun removeFromLibrary(trackId: String) {
        viewModelScope.launch {
            musicRepository.removeTrackFromLibrary(trackId)
        }
    }

    fun saveMetadataOverride(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        customArtworkUri: String?
    ) {
        viewModelScope.launch {
            musicRepository.saveMetadataOverride(trackId, title, artist, album, genre, customArtworkUri)
        }
    }

    suspend fun getTrackById(trackId: String): Track? = musicRepository.getTrackById(trackId)
}
