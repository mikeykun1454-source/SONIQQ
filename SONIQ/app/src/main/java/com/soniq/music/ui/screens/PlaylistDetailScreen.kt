package com.soniq.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.domain.model.PlaylistWithTracks
import com.soniq.music.domain.model.Track
import com.soniq.music.ui.components.EmptyStateCard
import com.soniq.music.ui.components.TrackRow

@Composable
fun PlaylistDetailScreen(
    data: PlaylistWithTracks?,
    onBack: () -> Unit,
    onRename: (String, String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onMoveTrack: (Int, Int) -> Unit,
    onTrackMore: (Track) -> Unit,
    bottomPadding: Dp
) {
    val palette = LocalSoniqGlass.current
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(data?.playlist?.name) { mutableStateOf(data?.playlist?.name.orEmpty()) }
    var descText by remember(data?.playlist?.description) { mutableStateOf(data?.playlist?.description.orEmpty()) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(
                    data?.playlist?.name ?: "Playlist",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
            }
            if (data != null) {
                IconButton(onClick = { showRename = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = palette.textPrimary)
                }
            }
        }

        if (data == null || data.tracks.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            EmptyStateCard(
                title = "Playlist Is Empty",
                message = "Tap the menu icon next to any song to add it to this playlist."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item {
                    Button(
                        onClick = { onPlayTrack(data.tracks.first(), data.tracks) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text("Play All (${data.tracks.size})")
                    }
                }
                itemsIndexed(data.tracks, key = { idx, t -> "pd_${idx}_${t.id}" }) { index, track ->
                    Column {
                        TrackRow(
                            track = track,
                            onClick = { onPlayTrack(track, data.tracks) },
                            onMoreClick = { onTrackMore(track) }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(enabled = index > 0, onClick = { onMoveTrack(index, index - 1) }) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = palette.textMuted)
                            }
                            IconButton(enabled = index < data.tracks.lastIndex, onClick = { onMoveTrack(index, index + 1) }) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = palette.textMuted)
                            }
                            IconButton(onClick = { onRemoveTrack(track.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.danger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Edit Playlist") },
            text = {
                Column {
                    OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { Text("Name") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = descText, onValueChange = { descText = it }, label = { Text("Description") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (renameText.isNotBlank()) {
                        onRename(renameText.trim(), descText.trim())
                        showRename = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } }
        )
    }
}
