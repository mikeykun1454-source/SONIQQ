package com.soniq.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soniq.music.domain.model.Album
import com.soniq.music.domain.model.OnlinePlaylistCard
import com.soniq.music.domain.model.Playlist
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.repository.MusicRepository
import com.soniq.music.domain.repository.PlaylistRepository
import com.soniq.music.domain.repository.SettingsRepository
import com.soniq.music.domain.repository.StreamingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val allLocalTracks: List<Track> = emptyList(),
    val recentlyPlayed: List<Track> = emptyList(),
    val recentlyAdded: List<Track> = emptyList(),
    val mostPlayed: List<Track> = emptyList(),
    val favorites: List<Track> = emptyList(),
    val recommended: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val continueListening: Track? = null,
    val trendingOnline: List<Track> = emptyList(),
    val featuredOnlinePlaylists: List<OnlinePlaylistCard> = emptyList(),
    val onlineNotice: String? = null,
    val isLoadingOnline: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val streamingRepository: StreamingRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _trendingOnline = MutableStateFlow<List<Track>>(emptyList())
    private val _featuredPlaylists = MutableStateFlow<List<OnlinePlaylistCard>>(emptyList())
    private val _onlineNotice = MutableStateFlow<String?>(null)
    private val _isLoadingOnline = MutableStateFlow(false)

    private val localCombined = combine(
        musicRepository.observeAllLocalTracks(),
        musicRepository.observeRecentlyPlayed(15),
        musicRepository.observeRecentlyAdded(15),
        musicRepository.observeMostPlayed(15),
        musicRepository.observeFavoriteTracks()
    ) { all, recent, added, most, favs ->
        LocalBundle(all, recent, added, most, favs)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        localCombined,
        playlistRepository.observePlaylists(),
        _trendingOnline,
        _featuredPlaylists,
        _onlineNotice
    ) { local, playlists, trending, onlinePlaylists, notice ->
        val albums = musicRepository.deriveAlbums(local.all)
        val recommended = (local.favorites + local.mostPlayed + local.added)
            .distinctBy { it.id }
            .take(12)
        HomeUiState(
            allLocalTracks = local.all,
            recentlyPlayed = local.recent,
            recentlyAdded = local.added,
            mostPlayed = local.most,
            favorites = local.favs,
            recommended = recommended,
            albums = albums,
            playlists = playlists,
            continueListening = local.recent.firstOrNull(),
            trendingOnline = trending,
            featuredOnlinePlaylists = onlinePlaylists,
            onlineNotice = notice,
            isLoadingOnline = _isLoadingOnline.value
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    val isLoadingOnline: StateFlow<Boolean> = _isLoadingOnline.asStateFlow()

    init {
        refreshOnlineFeed()
    }

    fun refreshOnlineFeed() {
        viewModelScope.launch {
            _isLoadingOnline.value = true
            val providerId = settingsRepository.preferences.first().activeProviderId
            val feed = streamingRepository.getHomeFeed(providerId)
            _trendingOnline.value = feed.trendingTracks.take(12)
            _featuredPlaylists.value = feed.featuredPlaylists.take(8)
            _onlineNotice.value = feed.error ?: feed.notice
            _isLoadingOnline.value = false
        }
    }

    private data class LocalBundle(
        val all: List<Track>,
        val recent: List<Track>,
        val added: List<Track>,
        val most: List<Track>,
        val favs: List<Track>
    )
}
