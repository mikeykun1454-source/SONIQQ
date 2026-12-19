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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.data.local.LyricsParser
import com.soniq.music.domain.model.LyricsData
import com.soniq.music.domain.model.Track
import com.soniq.music.ui.components.EmptyStateCard

@Composable
fun LyricsScreen(
    track: Track?,
    lyrics: LyricsData?,
    positionMs: Long,
    isLoading: Boolean,
    statusMessage: String?,
    onLookupOnline: () -> Unit,
    onSaveLyrics: (String) -> Unit,
    onDeleteLyrics: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalSoniqGlass.current
    var isEditing by remember { mutableStateOf(false) }
    var draft by remember(lyrics?.plainText) { mutableStateOf(lyrics?.plainText.orEmpty()) }

    val activeIndex = remember(lyrics?.syncedLines, positionMs) {
        lyrics?.let { LyricsParser.findActiveLineIndex(it.syncedLines, positionMs) } ?: -1
    }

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
                Column {
                    Text("Lyrics", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                    if (track != null) {
                        Text("${track.title} · ${track.artist}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                }
            }
            if (track != null) {
                Row {
                    IconButton(onClick = onLookupOnline) {
                        Icon(Icons.Rounded.Search, contentDescription = "Lookup lyrics", tint = palette.accent)
                    }
                    IconButton(onClick = { isEditing = !isEditing }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit lyrics", tint = palette.textPrimary)
                    }
                    if (lyrics != null) {
                        IconButton(onClick = onDeleteLyrics) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete lyrics", tint = palette.danger)
                        }
                    }
                }
            }
        }

        if (statusMessage != null) {
            Text(
                statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.accent,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        if (track == null) {
            EmptyStateCard("No Active Track", "Start playing a song to view, add, or sync lyrics.")
        } else if (isLoading) {
            Row(modifier = Modifier.fillMaxWidth().padding(32.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = palette.accent)
            }
        } else if (isEditing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .liquidGlassCard(cornerRadius = 22.dp)
                    .padding(16.dp)
            ) {
                Text("Add or Edit Lyrics (Plain or [mm:ss.xx] LRC)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    placeholder = { Text("[00:12.00] Paste synchronized LRC or plain lyrics here...") }
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveLyrics(draft)
                        isEditing = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Lyrics")
                }
            }
        } else if (lyrics == null || lyrics.plainText.isBlank()) {
            EmptyStateCard(
                title = "No Lyrics Available",
                message = "Tap Search to query the public LRCLIB API, or tap Edit to paste your own plain or LRC synchronized lyrics.",
                actionLabel = "Search LRCLIB",
                onAction = onLookupOnline
            )
        } else {
            Text(
                "Source: ${lyrics.sourceLabel} · ${if (lyrics.isSynced) "Synchronized (LRC)" else "Plain Text"}",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textMuted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
            ) {
                if (lyrics.isSynced) {
                    itemsIndexed(lyrics.syncedLines) { idx, line ->
                        val isActive = idx == activeIndex
                        Text(
                            text = line.text.ifBlank { "♪" },
                            style = if (isActive) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isActive) palette.accent else palette.textSecondary.copy(alpha = 0.72f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    item {
                        Text(
                            text = lyrics.plainText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}
