package com.soniq.music.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.soniq.music.core.theme.LiquidGlassBackdrop
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.domain.model.Track
import com.soniq.music.permissions.AudioPermissionManager
import com.soniq.music.ui.components.PersistentMiniPlayer
import com.soniq.music.ui.components.TrackOptionsSheet
import com.soniq.music.ui.screens.EqualizerScreen
import com.soniq.music.ui.screens.HomeScreen
import com.soniq.music.ui.screens.LibraryScreen
import com.soniq.music.ui.screens.LyricsScreen
import com.soniq.music.ui.screens.NowPlayingScreen
import com.soniq.music.ui.screens.PlaylistDetailScreen
import com.soniq.music.ui.screens.PlaylistsScreen
import com.soniq.music.ui.screens.ProviderSetupScreen
import com.soniq.music.ui.screens.SearchScreen
import com.soniq.music.ui.screens.SettingsScreen
import com.soniq.music.ui.screens.StreamingScreen
import com.soniq.music.ui.screens.TrackDetailsScreen
import com.soniq.music.ui.viewmodel.EqualizerViewModel
import com.soniq.music.ui.viewmodel.HomeViewModel
import com.soniq.music.ui.viewmodel.LibraryViewModel
import com.soniq.music.ui.viewmodel.LyricsViewModel
import com.soniq.music.ui.viewmodel.MainViewModel
import com.soniq.music.ui.viewmodel.PlaylistViewModel
import com.soniq.music.ui.viewmodel.SearchViewModel
import com.soniq.music.ui.viewmodel.SettingsViewModel
import com.soniq.music.ui.viewmodel.StreamingViewModel

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val STREAMING = "streaming"
    const val PLAYLISTS = "playlists"
    const val PLAYLIST_DETAIL = "playlist/{playlistId}"
    const val SEARCH = "search"
    const val NOW_PLAYING = "now_playing"
    const val EQUALIZER = "equalizer"
    const val LYRICS = "lyrics"
    const val SETTINGS = "settings"
    const val PROVIDER_SETUP = "provider_setup/{providerId}"
    const val TRACK_DETAILS = "track_details/{trackId}"

    fun playlistDetail(id: Long) = "playlist/$id"
    fun providerSetup(id: String) = "provider_setup/$id"
    fun trackDetails(id: String) = "track_details/$id"
}

private data class NavTab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun SoniqAppRoot(mainViewModel: MainViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
    val playback by mainViewModel.playbackState.collectAsStateWithLifecycle()
    val hasAudioPermission by mainViewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val isScanning by mainViewModel.isScanning.collectAsStateWithLifecycle()
    val scanMessage by mainViewModel.scanStatusMessage.collectAsStateWithLifecycle()
    val playlists by mainViewModel.playlists.collectAsStateWithLifecycle()

    val libraryViewModel: LibraryViewModel = hiltViewModel()
    val equalizerViewModel: EqualizerViewModel = hiltViewModel()
    val eqState by equalizerViewModel.state.collectAsStateWithLifecycle()

    var selectedTrackForMenu by remember { mutableStateOf<Track?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val audioGranted = result[AudioPermissionManager.requiredAudioPermission()] == true
        mainViewModel.onPermissionResult(audioGranted)
    }

    LaunchedEffect(scanMessage) {
        scanMessage?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearScanMessage()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showChrome = currentRoute in listOf(Routes.HOME, Routes.LIBRARY, Routes.STREAMING, Routes.PLAYLISTS)
    val bottomContentPadding = if (playback.currentTrack != null) 168.dp else 96.dp

    val tabs = remember {
        listOf(
            NavTab(Routes.HOME, "Home", Icons.Rounded.Home),
            NavTab(Routes.LIBRARY, "Library", Icons.Rounded.LibraryMusic),
            NavTab(Routes.STREAMING, "Stream", Icons.Rounded.Radio),
            NavTab(Routes.PLAYLISTS, "Playlists", Icons.Rounded.QueueMusic)
        )
    }

    LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (currentRoute == Routes.NOW_PLAYING) Modifier else Modifier.statusBarsPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Routes.HOME) {
                    val homeViewModel: HomeViewModel = hiltViewModel()
                    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                    val isLoadingOnline by homeViewModel.isLoadingOnline.collectAsStateWithLifecycle()

                    HomeScreen(
                        state = homeState,
                        language = prefs.language,
                        hasAudioPermission = hasAudioPermission,
                        isScanning = isScanning,
                        isLoadingOnline = isLoadingOnline,
                        currentTrackId = playback.currentTrack?.id,
                        onRequestPermission = { permissionLauncher.launch(AudioPermissionManager.startupPermissions()) },
                        onRefreshLibrary = { mainViewModel.scanLibrary() },
                        onRefreshOnline = { homeViewModel.refreshOnlineFeed() },
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenStreaming = { navController.navigate(Routes.STREAMING) },
                        onOpenLibraryTab = { tab ->
                            libraryViewModel.selectTab(tab)
                            navController.navigate(Routes.LIBRARY) { launchSingleTop = true }
                        },
                        onOpenPlaylists = { navController.navigate(Routes.PLAYLISTS) { launchSingleTop = true } },
                        onPlayTrack = { track, queue -> mainViewModel.playTrack(track, queue) },
                        onTrackMore = { selectedTrackForMenu = it },
                        bottomPadding = bottomContentPadding
                    )
                }

                composable(Routes.LIBRARY) {
                    val libState by libraryViewModel.uiState.collectAsStateWithLifecycle()
                    LibraryScreen(
                        state = libState,
                        currentTrackId = playback.currentTrack?.id,
                        onSelectTab = libraryViewModel::selectTab,
                        onSetSortOrder = libraryViewModel::setSortOrder,
                        onFilterChange = libraryViewModel::setFilterQuery,
                        onToggleFolderExclusion = libraryViewModel::toggleFolderExclusion,
                        onDetectDuplicates = libraryViewModel::detectDuplicates,
                        onRefreshLibrary = {
                            if (hasAudioPermission) mainViewModel.scanLibrary()
                            else permissionLauncher.launch(AudioPermissionManager.startupPermissions())
                        },
                        onPlayTrack = { track, queue -> mainViewModel.playTrack(track, queue) },
                        onTrackMore = { selectedTrackForMenu = it },
                        bottomPadding = bottomContentPadding
                    )
                }

                composable(Routes.STREAMING) {
                    val streamingViewModel: StreamingViewModel = hiltViewModel()
                    val providers by streamingViewModel.providers.collectAsStateWithLifecycle()
                    val activeId by streamingViewModel.activeProviderId.collectAsStateWithLifecycle()
                    val feed by streamingViewModel.homeFeed.collectAsStateWithLifecycle()
                    val searchResults by streamingViewModel.searchResults.collectAsStateWithLifecycle()
                    val recentOnline by streamingViewModel.recentlyPlayedOnline.collectAsStateWithLifecycle()
                    val onlineFavs by streamingViewModel.onlineFavorites.collectAsStateWithLifecycle()
                    val isLoading by streamingViewModel.isLoading.collectAsStateWithLifecycle()
                    val msg by streamingViewModel.message.collectAsStateWithLifecycle()

                    StreamingScreen(
                        providers = providers,
                        activeProviderId = activeId,
                        homeFeed = feed,
                        searchResults = searchResults,
                        recentlyPlayedOnline = recentOnline,
                        onlineFavorites = onlineFavs,
                        isLoading = isLoading,
                        message = msg,
                        onSelectProvider = streamingViewModel::selectProvider,
                        onRefresh = streamingViewModel::refreshFeed,
                        onSearch = streamingViewModel::searchOnline,
                        onOpenProviderSetup = { id -> navController.navigate(Routes.providerSetup(id)) },
                        onBuildDirectTrack = streamingViewModel::buildDirectStreamTrack,
                        onPlayTrack = { track, queue -> mainViewModel.playTrack(track, queue) },
                        onTrackMore = { selectedTrackForMenu = it },
                        bottomPadding = bottomContentPadding
                    )
                }

                composable(Routes.PLAYLISTS) {
                    val playlistViewModel: PlaylistViewModel = hiltViewModel()
                    val list by playlistViewModel.playlists.collectAsStateWithLifecycle()
                    val favs by playlistViewModel.favorites.collectAsStateWithLifecycle()
                    val added by playlistViewModel.recentlyAdded.collectAsStateWithLifecycle()
                    val most by playlistViewModel.mostPlayed.collectAsStateWithLifecycle()

                    PlaylistsScreen(
                        playlists = list,
                        favoritesCount = favs.size,
                        recentlyAddedCount = added.size,
                        mostPlayedCount = most.size,
                        onCreatePlaylist = playlistViewModel::createPlaylist,
                        onDeletePlaylist = playlistViewModel::deletePlaylist,
                        onOpenPlaylist = { id -> navController.navigate(Routes.playlistDetail(id)) },
                        onOpenSmartTab = { tab ->
                            libraryViewModel.selectTab(tab)
                            navController.navigate(Routes.LIBRARY) { launchSingleTop = true }
                        },
                        bottomPadding = bottomContentPadding
                    )
                }

                composable(
                    route = Routes.PLAYLIST_DETAIL,
                    arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
                ) { entry ->
                    val playlistId = entry.arguments?.getLong("playlistId") ?: return@composable
                    val playlistViewModel: PlaylistViewModel = hiltViewModel()
                    val detail by playlistViewModel.observePlaylist(playlistId)
                        .collectAsStateWithLifecycle(initialValue = null)

                    PlaylistDetailScreen(
                        data = detail,
                        onBack = { navController.popBackStack() },
                        onRename = { name, desc -> playlistViewModel.renamePlaylist(playlistId, name, desc) },
                        onPlayTrack = { t, q -> mainViewModel.playTrack(t, q) },
                        onRemoveTrack = { trackId -> playlistViewModel.removeTrack(playlistId, trackId) },
                        onMoveTrack = { from, to ->
                            detail?.tracks?.let { playlistViewModel.moveTrack(playlistId, it, from, to) }
                        },
                        onTrackMore = { selectedTrackForMenu = it },
                        bottomPadding = 90.dp
                    )
                }

                composable(Routes.SEARCH) {
                    val searchViewModel: SearchViewModel = hiltViewModel()
                    val query by searchViewModel.query.collectAsStateWithLifecycle()
                    val results by searchViewModel.results.collectAsStateWithLifecycle()
                    val history by searchViewModel.searchHistory.collectAsStateWithLifecycle()
                    val isSearching by searchViewModel.isSearchingOnline.collectAsStateWithLifecycle()

                    SearchScreen(
                        query = query,
                        results = results,
                        history = history,
                        isSearchingOnline = isSearching,
                        onQueryChange = searchViewModel::updateQuery,
                        onSubmit = searchViewModel::submitSearch,
                        onClearHistory = searchViewModel::clearHistory,
                        onPlayTrack = { t, q -> mainViewModel.playTrack(t, q) },
                        onTrackMore = { selectedTrackForMenu = it },
                        onOpenPlaylist = { id -> navController.navigate(Routes.playlistDetail(id)) },
                        onBack = { navController.popBackStack() },
                        bottomPadding = 90.dp
                    )
                }

                composable(Routes.NOW_PLAYING) {
                    NowPlayingScreen(
                        snapshot = playback,
                        visualizerLevels = eqState.waveformBytes,
                        onDismiss = { navController.popBackStack() },
                        onPlayPause = mainViewModel::togglePlayPause,
                        onNext = mainViewModel::next,
                        onPrevious = mainViewModel::previous,
                        onSeekTo = mainViewModel::seekTo,
                        onToggleShuffle = mainViewModel::toggleShuffle,
                        onCycleRepeat = mainViewModel::cycleRepeatMode,
                        onToggleFavorite = { playback.currentTrack?.let(mainViewModel::toggleFavorite) },
                        onSetSpeed = mainViewModel::setPlaybackSpeed,
                        onStartSleepTimer = mainViewModel::startSleepTimer,
                        onCancelSleepTimer = mainViewModel::cancelSleepTimer,
                        onJumpToQueueIndex = mainViewModel::jumpToQueueIndex,
                        onRemoveFromQueue = mainViewModel::removeFromQueue,
                        onOpenLyrics = { navController.navigate(Routes.LYRICS) },
                        onOpenEqualizer = { navController.navigate(Routes.EQUALIZER) },
                        onShare = { playback.currentTrack?.let { mainViewModel.shareTrack(context, it) } }
                    )
                }

                composable(Routes.EQUALIZER) {
                    EqualizerScreen(
                        state = eqState,
                        builtInPresets = equalizerViewModel.builtInPresets,
                        isPlaying = playback.isPlaying,
                        onToggleEnabled = equalizerViewModel::setEffectsEnabled,
                        onBandChange = equalizerViewModel::setBandLevel,
                        onBassBoostChange = equalizerViewModel::setBassBoost,
                        onVirtualizerChange = equalizerViewModel::setVirtualizer,
                        onLoudnessChange = equalizerViewModel::setLoudnessNormalization,
                        onApplyPreset = equalizerViewModel::applyPreset,
                        onSaveCustomPreset = equalizerViewModel::saveCustomPreset,
                        onDeleteCustomPreset = equalizerViewModel::deleteCustomPreset,
                        onReset = equalizerViewModel::resetEffects,
                        onToggleVisualizer = equalizerViewModel::setVisualizerActive,
                        onRefreshOutput = equalizerViewModel::refreshOutputDevice,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.LYRICS) {
                    val lyricsViewModel: LyricsViewModel = hiltViewModel()
                    val lyrics by lyricsViewModel.lyrics.collectAsStateWithLifecycle()
                    val isLoading by lyricsViewModel.isLoading.collectAsStateWithLifecycle()
                    val status by lyricsViewModel.statusMessage.collectAsStateWithLifecycle()

                    LaunchedEffect(playback.currentTrack?.id) {
                        playback.currentTrack?.let(lyricsViewModel::loadForTrack)
                    }

                    LyricsScreen(
                        track = playback.currentTrack,
                        lyrics = lyrics,
                        positionMs = playback.positionMs,
                        isLoading = isLoading,
                        statusMessage = status,
                        onLookupOnline = { playback.currentTrack?.let(lyricsViewModel::lookupOnline) },
                        onSaveLyrics = { text -> playback.currentTrack?.let { lyricsViewModel.saveLyrics(it, text) } },
                        onDeleteLyrics = { playback.currentTrack?.id?.let(lyricsViewModel::deleteLyrics) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.SETTINGS) {
                    val settingsViewModel: SettingsViewModel = hiltViewModel()
                    val totalTracks by settingsViewModel.totalTrackCount.collectAsStateWithLifecycle()
                    val totalBytes by settingsViewModel.totalLibraryBytes.collectAsStateWithLifecycle()
                    val backupStatus by settingsViewModel.backupStatus.collectAsStateWithLifecycle()

                    SettingsScreen(
                        prefs = prefs,
                        totalTracks = totalTracks,
                        totalLibraryBytes = totalBytes,
                        backupStatus = backupStatus,
                        onSetTheme = settingsViewModel::setThemeMode,
                        onSetLanguage = settingsViewModel::setLanguage,
                        onSetAccent = settingsViewModel::setAccentOption,
                        onSetReducedMotion = settingsViewModel::setReducedMotion,
                        onSetGlassIntensity = settingsViewModel::setGlassIntensity,
                        onSetCrossfadeMs = settingsViewModel::setCrossfadeMs,
                        onSetGapless = settingsViewModel::setGaplessPlayback,
                        onSetNormalization = settingsViewModel::setVolumeNormalization,
                        onSetAutoScan = settingsViewModel::setAutoScan,
                        onSetMinDuration = settingsViewModel::setMinTrackDuration,
                        onExportBackup = settingsViewModel::exportBackup,
                        onImportBackup = settingsViewModel::importBackup,
                        onOpenEqualizer = { navController.navigate(Routes.EQUALIZER) },
                        onOpenProviders = { navController.navigate(Routes.STREAMING) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.PROVIDER_SETUP,
                    arguments = listOf(navArgument("providerId") { type = NavType.StringType })
                ) { entry ->
                    val providerId = entry.arguments?.getString("providerId") ?: "audius_open"
                    val streamingViewModel: StreamingViewModel = hiltViewModel()
                    val providers by streamingViewModel.providers.collectAsStateWithLifecycle()
                    val msg by streamingViewModel.message.collectAsStateWithLifecycle()
                    val provider = providers.firstOrNull { it.id == providerId } ?: providers.first()

                    ProviderSetupScreen(
                        provider = provider,
                        statusMessage = msg,
                        onSaveApiKey = { key -> streamingViewModel.saveApiKey(providerId, key) },
                        onDisconnect = { streamingViewModel.disconnectProvider(providerId) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.TRACK_DETAILS,
                    arguments = listOf(navArgument("trackId") { type = NavType.StringType })
                ) { entry ->
                    val trackId = entry.arguments?.getString("trackId") ?: return@composable
                    var loadedTrack by remember(trackId) { mutableStateOf<Track?>(null) }

                    LaunchedEffect(trackId) {
                        loadedTrack = libraryViewModel.getTrackById(trackId)
                            ?: playback.currentTrack?.takeIf { it.id == trackId }
                    }

                    loadedTrack?.let { t ->
                        TrackDetailsScreen(
                            track = t,
                            onSaveMetadata = { title, artist, album, genre, art ->
                                libraryViewModel.saveMetadataOverride(t.id, title, artist, album, genre, art)
                            },
                            onRemoveFromLibrary = { libraryViewModel.removeFromLibrary(t.id) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            if (showChrome) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PersistentMiniPlayer(
                        snapshot = playback,
                        onExpand = { navController.navigate(Routes.NOW_PLAYING) },
                        onPlayPause = mainViewModel::togglePlayPause,
                        onNext = mainViewModel::next,
                        onToggleFavorite = { playback.currentTrack?.let(mainViewModel::toggleFavorite) }
                    )

                    FloatingLiquidNavBar(
                        tabs = tabs,
                        currentRoute = currentRoute,
                        onSelect = { route ->
                            navController.navigate(route) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            )
        }
    }

    selectedTrackForMenu?.let { track ->
        TrackOptionsSheet(
            track = track,
            playlists = playlists,
            onDismiss = { selectedTrackForMenu = null },
            onPlayNext = { mainViewModel.playNext(track) },
            onAddToQueue = { mainViewModel.addToQueue(track) },
            onToggleFavorite = { mainViewModel.toggleFavorite(track) },
            onAddToPlaylist = { playlistId -> mainViewModel.addTrackToPlaylist(playlistId, track) },
            onCreatePlaylistWithTrack = { name -> mainViewModel.createPlaylistAndAdd(name, track) },
            onOpenDetails = { navController.navigate(Routes.trackDetails(track.id)) },
            onShare = { mainViewModel.shareTrack(context, track) }
        )
    }
}

@Composable
private fun FloatingLiquidNavBar(
    tabs: List<NavTab>,
    currentRoute: String?,
    onSelect: (String) -> Unit
) {
    val palette = LocalSoniqGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .liquidGlassCard(cornerRadius = 26.dp, elevated = true)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(tab.route) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) palette.accent else palette.textMuted,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) palette.accent else palette.textMuted
                )
            }
        }
    }
}
