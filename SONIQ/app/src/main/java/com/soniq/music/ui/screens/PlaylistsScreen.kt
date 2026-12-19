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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.domain.model.Playlist
import com.soniq.music.domain.model.Track
import com.soniq.music.ui.components.EmptyStateCard
import com.soniq.music.ui.components.SectionHeader
import com.soniq.music.ui.components.SoniqArtwork
import com.soniq.music.ui.viewmodel.LibraryTab

@Composable
fun PlaylistsScreen(
    playlists: List<Playlist>,
    favoritesCount: Int,
    recentlyAddedCount: Int,
    mostPlayedCount: Int,
    onCreatePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenSmartTab: (LibraryTab) -> Unit,
    bottomPadding: Dp
) {
    val palette = LocalSoniqGlass.current
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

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
                Text("Playlists", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                IconButton(onClick = { showCreate = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create playlist", tint = palette.accent, modifier = Modifier.size(28.dp))
                }
            }
        }

        item {
            SectionHeader("Smart Playlists")
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmartPlaylistCard("Favorites", "$favoritesCount tracks", Icons.Rounded.Favorite, Modifier.weight(1f)) {
                    onOpenSmartTab(LibraryTab.FAVORITES)
                }
                SmartPlaylistCard("Added", "$recentlyAddedCount tracks", Icons.Rounded.NewReleases, Modifier.weight(1f)) {
                    onOpenSmartTab(LibraryTab.RECENTLY_ADDED)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmartPlaylistCard("Most Played", "$mostPlayedCount tracks", Icons.Rounded.TrendingUp, Modifier.weight(1f)) {
                    onOpenSmartTab(LibraryTab.MOST_PLAYED)
                }
                SmartPlaylistCard("Recent", "Listening history", Icons.Rounded.History, Modifier.weight(1f)) {
                    onOpenSmartTab(LibraryTab.RECENTLY_PLAYED)
                }
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
            SectionHeader("Local Custom Playlists (${playlists.size})")
        }

        if (playlists.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Custom Playlists Yet",
                    message = "Create playlists stored offline in Room database and back them up anytime.",
                    actionLabel = "Create Playlist",
                    onAction = { showCreate = true }
                )
            }
        } else {
            items(playlists, key = { "pl_${it.id}" }) { playlist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlaylist(playlist.id) }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoniqArtwork(playlist.artworkUri, playlist.name, Modifier.size(54.dp), cornerRadius = 14.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            if (playlist.description.isNotBlank()) playlist.description else if (playlist.isLocal) "Stored locally" else "Provider playlist",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = palette.textMuted)
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Playlist") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onCreatePlaylist(name.trim(), desc.trim())
                        name = ""; desc = ""
                        showCreate = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SmartPlaylistCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalSoniqGlass.current
    Column(
        modifier = modifier
            .liquidGlassCard(cornerRadius = 20.dp)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}
