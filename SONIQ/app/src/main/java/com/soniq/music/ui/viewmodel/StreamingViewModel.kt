package com.soniq.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soniq.music.domain.model.ProviderResult
import com.soniq.music.domain.model.StreamingHomeFeed
import com.soniq.music.domain.model.StreamingProviderInfo
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.repository.SettingsRepository
import com.soniq.music.domain.repository.StreamingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StreamingViewModel @Inject constructor(
    private val streamingRepository: StreamingRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _providers = MutableStateFlow<List<StreamingProviderInfo>>(streamingRepository.getProviders())
    val providers: StateFlow<List<StreamingProviderInfo>> = _providers.asStateFlow()

    private val _activeProviderId = MutableStateFlow("audius_open")
    val activeProviderId: StateFlow<String> = _activeProviderId.asStateFlow()

    private val _homeFeed = MutableStateFlow<StreamingHomeFeed?>(null)
    val homeFeed: StateFlow<StreamingHomeFeed?> = _homeFeed.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Track>>(emptyList())
    val searchResults: StateFlow<List<Track>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val recentlyPlayedOnline: StateFlow<List<Track>> = streamingRepository.observeRecentlyPlayedOnline(15)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val onlineFavorites: StateFlow<List<Track>> = streamingRepository.observeOnlineFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val saved = settingsRepository.preferences.first().activeProviderId
            _activeProviderId.value = saved
            loadFeed(saved)
        }
    }

    fun selectProvider(providerId: String) {
        _activeProviderId.value = providerId
        _searchResults.value = emptyList()
        _message.value = null
        viewModelScope.launch {
            settingsRepository.update { it.copy(activeProviderId = providerId) }
            loadFeed(providerId)
        }
    }

    fun refreshFeed() {
        loadFeed(_activeProviderId.value)
    }

    private fun loadFeed(providerId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _providers.value = streamingRepository.getProviders()
            _homeFeed.value = streamingRepository.getHomeFeed(providerId)
            _isLoading.value = false
        }
    }

    fun searchOnline(query: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _message.value = null
            when (val res = streamingRepository.search(_activeProviderId.value, query)) {
                is ProviderResult.Success -> {
                    _searchResults.value = res.data
                    _message.value = res.notice
                }
                is ProviderResult.NeedsSetup -> {
                    _searchResults.value = emptyList()
                    _message.value = res.message
                }
                is ProviderResult.Error -> {
                    _searchResults.value = emptyList()
                    _message.value = res.message
                }
            }
            _isLoading.value = false
        }
    }

    fun saveApiKey(providerId: String, apiKey: String) {
        streamingRepository.saveProviderApiKey(providerId, apiKey)
        _providers.value = streamingRepository.getProviders()
        _message.value = "API credential saved securely using Android Keystore."
        if (_activeProviderId.value == providerId) loadFeed(providerId)
    }

    fun disconnectProvider(providerId: String) {
        streamingRepository.disconnectProvider(providerId)
        _providers.value = streamingRepository.getProviders()
        _message.value = "Provider disconnected and stored credentials removed."
        if (_activeProviderId.value == providerId) loadFeed(providerId)
    }

    suspend fun buildDirectStreamTrack(title: String, artist: String, url: String): Track? {
        return streamingRepository.createDirectStreamTrack(title, artist, url)
    }

    fun clearMessage() {
        _message.value = null
    }
}
