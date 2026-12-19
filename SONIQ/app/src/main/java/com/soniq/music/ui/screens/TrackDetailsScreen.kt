package com.soniq.music.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.core.util.FormatUtils
import com.soniq.music.domain.model.Track
import com.soniq.music.ui.components.SoniqArtwork

@Composable
fun TrackDetailsScreen(
    track: Track,
    onSaveMetadata: (String, String, String, String, String?) -> Unit,
    onRemoveFromLibrary: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalSoniqGlass.current
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var genre by remember(track.id) { mutableStateOf(track.genre) }
    var artworkUri by remember(track.id) { mutableStateOf(track.artworkUri) }
    var confirmRemove by remember { mutableStateOf(false) }
    var savedBanner by remember { mutableStateOf(false) }

    val artPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) artworkUri = uri.toString()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 110.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("Track Details", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .liquidGlassCard(cornerRadius = 24.dp)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SoniqArtwork(artworkUri, title, Modifier.size(136.dp), cornerRadius = 22.dp)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { artPicker.launch("image/*") }) {
                Text("Choose Custom Artwork")
            }

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text("Album") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onSaveMetadata(title, artist, album, genre, artworkUri)
                    savedBanner = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Library Metadata")
            }
            if (savedBanner) {
                Spacer(Modifier.height(6.dp))
                Text("Saved locally without altering your original audio file.", style = MaterialTheme.typography.bodyMedium, color = palette.accent)
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .liquidGlassCard(cornerRadius = 22.dp)
                .padding(18.dp)
        ) {
            Text("File Information", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(8.dp))
            InfoRow("Source", track.providerName ?: track.source.name)
            InfoRow("Duration", FormatUtils.formatDuration(track.durationMs))
            InfoRow("Format", track.mimeType.ifBlank { "Audio" })
            InfoRow("Bitrate", FormatUtils.formatBitrate(track.bitrateBps))
            InfoRow("Size", FormatUtils.formatFileSize(track.fileSizeBytes))
            InfoRow("Folder", track.folderPath.ifBlank { "Online Stream" })
            InfoRow("Play Count", track.playCount.toString())

            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = { confirmRemove = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Remove from SONIQ Library", color = palette.danger)
            }
        }
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove from Library?") },
            text = { Text("This hides the track from SONIQ without deleting the original file from device storage.") },
            confirmButton = {
                Button(onClick = {
                    confirmRemove = false
                    onRemoveFromLibrary()
                    onBack()
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val palette = LocalSoniqGlass.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted, modifier = Modifier.weight(0.36f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(0.64f))
    }
}
