package com.soniq.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.domain.model.ProviderAuthState
import com.soniq.music.domain.model.StreamingHomeFeed
import com.soniq.music.domain.model.StreamingProviderInfo
import com.soniq.music.domain.model.Track
import com.soniq.music.streaming.DirectStreamProvider
import com.soniq.music.ui.components.EmptyStateCard
import com.soniq.music.ui.components.SectionHeader
import com.soniq.music.ui.components.TrackCard
import com.soniq.music.ui.components.TrackRow
import kotlinx.coroutines.launch

@Composable
fun StreamingScreen(
    providers: List<StreamingProviderInfo>,
    activeProviderId: String,
    homeFeed: StreamingHomeFeed?,
    searchResults: List<Track>,
    recentlyPlayedOnline: List<Track>,
    onlineFavorites: List<Track>,
    isLoading: Boolean,
    message: String?,
    onSelectProvider: (String) -> Unit,
    onRefresh: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenProviderSetup: (String) -> Unit,
    onBuildDirectTrack: suspend (String, String, String) -> Track?,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    bottomPadding: Dp
) {
    val palette = LocalSoniqGlass.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var directUrl by remember { mutableStateOf("") }
    var directTitle by remember { mutableStateOf("") }
    var directError by remember { mutableStateOf<String?>(null) }

    val activeProvider = providers.firstOrNull { it.id == activeProviderId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Streaming", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                Row {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = palette.textPrimary)
                    }
                    IconButton(onClick = { onOpenProviderSetup(activeProviderId) }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Provider Setup", tint = palette.textPrimary)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                providers.forEach { provider ->
                    FilterChip(
                        selected = provider.id == activeProviderId,
                        onClick = { onSelectProvider(provider.id) },
                        label = { Text(provider.name.substringBefore(" (")) }
                    )
                }
            }
        }

        if (activeProvider?.authState == ProviderAuthState.NEEDS_SETUP) {
            item {
                Spacer(Modifier.height(10.dp))
                EmptyStateCard(
                    title = "${activeProvider.name} Needs Setup",
                    message = activeProvider.setupSteps.joinToString("\n"),
                    actionLabel = "Configure Provider",
                    onAction = { onOpenProviderSetup(activeProvider.id) }
                )
            }
        }

        if (activeProviderId == DirectStreamProvider.PROVIDER_ID) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .liquidGlassCard(cornerRadius = 22.dp)
                        .padding(16.dp)
                ) {
                    Text("Play Direct HTTPS Audio Stream", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Enter an authorized direct HTTPS audio URL (MP3, AAC, OGG, FLAC). SONIQ never scrapes or bypasses DRM.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = directTitle,
                        onValueChange = { directTitle = it },
                        label = { Text("Stream title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = directUrl,
                        onValueChange = { directUrl = it; directError = null },
                        label = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    directError?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.danger)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                val track = onBuildDirectTrack(directTitle, "Direct HTTPS", directUrl)
                                if (track != null) {
                                    onPlayTrack(track, listOf(track))
                                } else {
                                    directError = "Please enter a valid HTTPS audio URL."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Play Stream")
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search online catalog...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSearch(query) }) {
                        Text("Search")
                    }
                }
            }
        }

        if (message != null || homeFeed?.notice != null || homeFeed?.error != null) {
            item {
                Text(
                    text = message ?: homeFeed?.error ?: homeFeed?.notice.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (homeFeed?.error != null) palette.danger else palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
        }

        if (isLoading) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(30.dp))
                }
            }
        }

        if (searchResults.isNotEmpty()) {
            item { SectionHeader("Search Results (${searchResults.size})") }
            items(searchResults, key = { "sr_${it.id}" }) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlayTrack(track, searchResults) },
                    onMoreClick = { onTrackMore(track) }
                )
            }
        }

        if (homeFeed != null && homeFeed.trendingTracks.isNotEmpty()) {
            item { SectionHeader("Trending Tracks") }
            items(homeFeed.trendingTracks, key = { "tr_${it.id}" }) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlayTrack(track, homeFeed.trendingTracks) },
                    onMoreClick = { onTrackMore(track) }
                )
            }
        }

        if (onlineFavorites.isNotEmpty()) {
            item {
                Spacer(Modifier.height(10.dp))
                SectionHeader("Saved Online Favorites")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(onlineFavorites, key = { "of_${it.id}" }) { track ->
                        TrackCard(track = track, onClick = { onPlayTrack(track, onlineFavorites) })
                    }
                }
            }
        }

        if (recentlyPlayedOnline.isNotEmpty()) {
            item {
                Spacer(Modifier.height(10.dp))
                SectionHeader("Recently Streamed")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentlyPlayedOnline, key = { "rpo_${it.id}" }) { track ->
                        TrackCard(track = track, onClick = { onPlayTrack(track, recentlyPlayedOnline) })
                    }
                }
            }
        }
    }
}
