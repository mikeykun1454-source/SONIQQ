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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.domain.model.SortOrder
import com.soniq.music.domain.model.Track
import com.soniq.music.ui.components.EmptyStateCard
import com.soniq.music.ui.components.SoniqArtwork
import com.soniq.music.ui.components.TrackRow
import com.soniq.music.ui.viewmodel.LibraryTab
import com.soniq.music.ui.viewmodel.LibraryUiState

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    currentTrackId: String?,
    onSelectTab: (LibraryTab) -> Unit,
    onSetSortOrder: (SortOrder) -> Unit,
    onFilterChange: (String) -> Unit,
    onToggleFolderExclusion: (com.soniq.music.domain.model.FolderInfo) -> Unit,
    onDetectDuplicates: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    bottomPadding: Dp
) {
    val palette = LocalSoniqGlass.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val activeTrackList = when (state.selectedTab) {
        LibraryTab.FAVORITES -> state.favoriteTracks
        LibraryTab.RECENTLY_PLAYED -> state.recentlyPlayed
        LibraryTab.RECENTLY_ADDED -> state.recentlyAdded
        LibraryTab.MOST_PLAYED -> state.mostPlayed
        else -> state.tracks
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Library", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
            Row {
                TextButton(onClick = onDetectDuplicates) {
                    Text("Duplicates", color = palette.accent)
                }
                IconButton(onClick = { sortMenuExpanded = true }) {
                    Icon(Icons.Rounded.Sort, contentDescription = "Sort", tint = palette.textPrimary)
                }
                DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                    SortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = { Text(order.label()) },
                            onClick = {
                                onSetSortOrder(order)
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
                IconButton(onClick = onRefreshLibrary) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Scan", tint = palette.textPrimary)
                }
            }
        }

        OutlinedTextField(
            value = state.filterQuery,
            onValueChange = onFilterChange,
            placeholder = { Text("Filter songs, artists, albums...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryTab.entries.forEach { tab ->
                FilterChip(
                    selected = state.selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    label = { Text(tab.label()) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            if (state.duplicates.isNotEmpty() && state.selectedTab == LibraryTab.SONGS) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                            .liquidGlassCard(cornerRadius = 18.dp)
                            .padding(14.dp)
                    ) {
                        Text(
                            "Duplicate Groups Detected (${state.duplicates.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accent
                        )
                        Spacer(Modifier.height(4.dp))
                        state.duplicates.take(3).forEach { group ->
                            Text(
                                "${group.first().title} — ${group.size} matching copies",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            when (state.selectedTab) {
                LibraryTab.ALBUMS -> {
                    if (state.albums.isEmpty()) {
                        item { EmptyStateCard("No Albums", "Scan your device music to browse albums.") }
                    } else {
                        items(state.albums, key = { "alb_${it.name}_${it.artist}" }) { album ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val albumTracks = state.tracks.filter { it.album == album.name }
                                        if (albumTracks.isNotEmpty()) onPlayTrack(albumTracks.first(), albumTracks)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoniqArtwork(album.artworkUri, album.name, Modifier.size(54.dp), cornerRadius = 14.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(album.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${album.artist} · ${album.trackCount} tracks", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }

                LibraryTab.ARTISTS -> {
                    if (state.artists.isEmpty()) {
                        item { EmptyStateCard("No Artists", "Scan your device music to browse artists.") }
                    } else {
                        items(state.artists, key = { "art_${it.name}" }) { artist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val artistTracks = state.tracks.filter { it.artist == artist.name }
                                        if (artistTracks.isNotEmpty()) onPlayTrack(artistTracks.first(), artistTracks)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoniqArtwork(artist.artworkUri, artist.name, Modifier.size(52.dp), cornerRadius = 26.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artist.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text("${artist.albumCount} albums · ${artist.trackCount} tracks", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }

                LibraryTab.GENRES -> {
                    if (state.genres.isEmpty()) {
                        item { EmptyStateCard("No Genres", "Genre metadata will appear after scanning local audio.") }
                    } else {
                        items(state.genres, key = { "gen_${it.name}" }) { genre ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val gTracks = state.tracks.filter { it.genre == genre.name }
                                        if (gTracks.isNotEmpty()) onPlayTrack(gTracks.first(), gTracks)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoniqArtwork(genre.artworkUri, genre.name, Modifier.size(46.dp), cornerRadius = 12.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(genre.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text("${genre.trackCount} tracks", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }

                LibraryTab.FOLDERS -> {
                    if (state.folders.isEmpty()) {
                        item { EmptyStateCard("No Folders", "Device audio folders will appear after scanning.") }
                    } else {
                        items(state.folders, key = { "fld_${it.path}" }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (folder.isExcluded) Icons.Rounded.FolderOff else Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = if (folder.isExcluded) palette.textMuted else palette.accent,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${folder.trackCount} tracks · ${if (folder.isExcluded) "Excluded" else "Included"}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                                TextButton(onClick = { onToggleFolderExclusion(folder) }) {
                                    Text(if (folder.isExcluded) "Include" else "Exclude")
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (activeTrackList.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Tracks Here",
                                message = "Grant storage permission and scan your device music to populate this list.",
                                actionLabel = "Scan Now",
                                onAction = onRefreshLibrary
                            )
                        }
                    } else {
                        items(activeTrackList, key = { "tr_${state.selectedTab.name}_${it.id}" }) { track ->
                            TrackRow(
                                track = track,
                                isActive = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, activeTrackList) },
                                onMoreClick = { onTrackMore(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LibraryTab.label(): String = when (this) {
    LibraryTab.SONGS -> "Songs"
    LibraryTab.ALBUMS -> "Albums"
    LibraryTab.ARTISTS -> "Artists"
    LibraryTab.GENRES -> "Genres"
    LibraryTab.FOLDERS -> "Folders"
    LibraryTab.FAVORITES -> "Favorites"
    LibraryTab.RECENTLY_PLAYED -> "Recent"
    LibraryTab.RECENTLY_ADDED -> "Added"
    LibraryTab.MOST_PLAYED -> "Most Played"
}

private fun SortOrder.label(): String = when (this) {
    SortOrder.TITLE_ASC -> "Title (A–Z)"
    SortOrder.TITLE_DESC -> "Title (Z–A)"
    SortOrder.ARTIST_ASC -> "Artist"
    SortOrder.ALBUM_ASC -> "Album"
    SortOrder.DURATION_DESC -> "Duration"
    SortOrder.DATE_ADDED_DESC -> "Recently Added"
    SortOrder.PLAY_COUNT_DESC -> "Most Played"
}
