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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.domain.model.SearchResults
import com.soniq.music.domain.model.Track
import com.soniq.music.ui.components.EmptyStateCard
import com.soniq.music.ui.components.SectionHeader
import com.soniq.music.ui.components.TrackRow

@Composable
fun SearchScreen(
    query: String,
    results: SearchResults,
    history: List<String>,
    isSearchingOnline: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onBack: () -> Unit,
    bottomPadding: Dp
) {
    val palette = LocalSoniqGlass.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search songs, artists, albums, online...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onSubmit(query) }) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = palette.accent)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            if (query.isBlank()) {
                if (history.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Recent Searches",
                            actionLabel = "Clear",
                            onAction = onClearHistory
                        )
                    }
                    items(history, key = { "hist_$it" }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSubmit(item) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(20.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                } else {
                    item {
                        Spacer(Modifier.height(20.dp))
                        EmptyStateCard(
                            title = "Global Search",
                            message = "Search across local songs, albums, artists, genres, folders, playlists, and connected legal streaming providers."
                        )
                    }
                }
            } else {
                if (results.localTracks.isNotEmpty()) {
                    item { SectionHeader(title = "Local Songs (${results.localTracks.size})") }
                    items(results.localTracks, key = { "loc_${it.id}" }) { track ->
                        TrackRow(
                            track = track,
                            onClick = { onPlayTrack(track, results.localTracks) },
                            onMoreClick = { onTrackMore(track) }
                        )
                    }
                }

                if (results.matchingPlaylists.isNotEmpty()) {
                    item { SectionHeader(title = "Local Playlists") }
                    items(results.matchingPlaylists, key = { "pl_${it.id}" }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(pl.id) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("Local Playlist", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                        }
                    }
                }

                if (results.localAlbums.isNotEmpty()) {
                    item { SectionHeader(title = "Albums (${results.localAlbums.size})") }
                    items(results.localAlbums, key = { "sa_${it.name}" }) { alb ->
                        Text(
                            "${alb.name} · ${alb.artist}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = "Online Streaming Results",
                        actionLabel = if (isSearchingOnline) "Searching..." else "Search Online",
                        onAction = { onSubmit(query) }
                    )
                }

                if (isSearchingOnline) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(26.dp))
                        }
                    }
                } else if (results.onlineTracks.isNotEmpty()) {
                    items(results.onlineTracks, key = { "on_${it.id}" }) { track ->
                        TrackRow(
                            track = track,
                            onClick = { onPlayTrack(track, results.onlineTracks) },
                            onMoreClick = { onTrackMore(track) }
                        )
                    }
                } else {
                    item {
                        Text(
                            results.onlineError ?: "Press Enter or tap Search Online to query your active streaming provider.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
