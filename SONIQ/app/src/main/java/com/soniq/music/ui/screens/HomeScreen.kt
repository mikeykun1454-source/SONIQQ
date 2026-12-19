package com.soniq.music.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soniq.music.R
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.core.util.FormatUtils
import com.soniq.music.core.util.LocaleHelper
import com.soniq.music.domain.model.AppLanguage
import com.soniq.music.domain.model.Track
import com.soniq.music.ui.components.EmptyStateCard
import com.soniq.music.ui.components.SectionHeader
import com.soniq.music.ui.components.SoniqArtwork
import com.soniq.music.ui.components.TrackCard
import com.soniq.music.ui.components.TrackRow
import com.soniq.music.ui.viewmodel.HomeUiState
import com.soniq.music.ui.viewmodel.LibraryTab
import java.util.Calendar

@Composable
fun HomeScreen(
    state: HomeUiState,
    language: AppLanguage,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    isLoadingOnline: Boolean,
    currentTrackId: String?,
    onRequestPermission: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onRefreshOnline: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStreaming: () -> Unit,
    onOpenLibraryTab: (LibraryTab) -> Unit,
    onOpenPlaylists: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val palette = LocalSoniqGlass.current
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = remember(hour, language) {
        FormatUtils.greetingForHour(hour, LocaleHelper.isBengaliActive(language))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$greeting · ${stringResource(R.string.tagline)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search", tint = palette.textPrimary)
                    }
                    IconButton(onClick = onRefreshLibrary) {
                        if (isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Library", tint = palette.textPrimary)
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = palette.textPrimary)
                    }
                }
            }
        }

        if (!hasAudioPermission) {
            item {
                Spacer(Modifier.height(10.dp))
                EmptyStateCard(
                    title = stringResource(R.string.permission_audio_title),
                    message = stringResource(R.string.permission_audio_desc),
                    actionLabel = stringResource(R.string.grant_permission),
                    onAction = onRequestPermission
                )
            }
        }

        state.continueListening?.let { track ->
            item {
                Spacer(Modifier.height(12.dp))
                SectionHeader(title = stringResource(R.string.continue_listening))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .liquidGlassCard(cornerRadius = 24.dp, elevated = true)
                        .clickable { onPlayTrack(track, state.recentlyPlayed.ifEmpty { listOf(track) }) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoniqArtwork(track.artworkUri, track.title, Modifier.size(68.dp), cornerRadius = 16.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} · ${track.album}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onPlayTrack(track, state.recentlyPlayed.ifEmpty { listOf(track) }) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume")
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
            SectionHeader(title = stringResource(R.string.quick_access))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickAccessTile("Albums", Icons.Rounded.Album, Modifier.weight(1f)) { onOpenLibraryTab(LibraryTab.ALBUMS) }
                QuickAccessTile("Artists", Icons.Rounded.Person, Modifier.weight(1f)) { onOpenLibraryTab(LibraryTab.ARTISTS) }
                QuickAccessTile("Folders", Icons.Rounded.Folder, Modifier.weight(1f)) { onOpenLibraryTab(LibraryTab.FOLDERS) }
                QuickAccessTile("Playlists", Icons.Rounded.QueueMusic, Modifier.weight(1f)) { onOpenPlaylists() }
            }
        }

        if (state.recentlyPlayed.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                SectionHeader(title = stringResource(R.string.recently_played))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.recentlyPlayed, key = { "rp_${it.id}" }) { track ->
                        TrackCard(track = track, onClick = { onPlayTrack(track, state.recentlyPlayed) })
                    }
                }
            }
        }

        if (state.recentlyAdded.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                SectionHeader(
                    title = stringResource(R.string.recently_added),
                    actionLabel = "See All",
                    onAction = { onOpenLibraryTab(LibraryTab.RECENTLY_ADDED) }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.recentlyAdded, key = { "ra_${it.id}" }) { track ->
                        TrackCard(track = track, onClick = { onPlayTrack(track, state.recentlyAdded) })
                    }
                }
            }
        }

        if (state.mostPlayed.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                SectionHeader(
                    title = stringResource(R.string.most_played),
                    actionLabel = "See All",
                    onAction = { onOpenLibraryTab(LibraryTab.MOST_PLAYED) }
                )
            }
            items(state.mostPlayed.take(5), key = { "mp_${it.id}" }) { track ->
                TrackRow(
                    track = track,
                    isActive = track.id == currentTrackId,
                    onClick = { onPlayTrack(track, state.mostPlayed) },
                    onMoreClick = { onTrackMore(track) }
                )
            }
        }

        if (state.favorites.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                SectionHeader(
                    title = stringResource(R.string.favorite_tracks),
                    actionLabel = "Open",
                    onAction = { onOpenLibraryTab(LibraryTab.FAVORITES) }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.favorites, key = { "fav_${it.id}" }) { track ->
                        TrackCard(track = track, onClick = { onPlayTrack(track, state.favorites) })
                    }
                }
            }
        }

        if (state.recommended.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                SectionHeader(title = stringResource(R.string.recommended_music))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.recommended, key = { "rec_${it.id}" }) { track ->
                        TrackCard(track = track, onClick = { onPlayTrack(track, state.recommended) })
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
            SectionHeader(
                title = stringResource(R.string.trending_online),
                actionLabel = "Explore",
                onAction = onOpenStreaming
            )
            if (isLoadingOnline) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(26.dp))
                }
            } else if (state.trendingOnline.isEmpty()) {
                EmptyStateCard(
                    title = "Online Discovery Unavailable",
                    message = state.onlineNotice ?: "Connect to the internet or configure a streaming provider to browse trending tracks.",
                    actionLabel = "Retry",
                    onAction = onRefreshOnline
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.trendingOnline, key = { "on_${it.id}" }) { track ->
                        TrackCard(track = track, onClick = { onPlayTrack(track, state.trendingOnline) })
                    }
                }
            }
        }

        if (state.allLocalTracks.isEmpty() && hasAudioPermission && !isScanning) {
            item {
                Spacer(Modifier.height(20.dp))
                EmptyStateCard(
                    title = "No Local Audio Found",
                    message = "Add MP3, FLAC, WAV, AAC, M4A, or OGG files to your device and scan again.",
                    actionLabel = "Scan Device",
                    onAction = onRefreshLibrary
                )
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalSoniqGlass.current
    Column(
        modifier = modifier
            .liquidGlassCard(cornerRadius = 18.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = palette.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
