package com.soniq.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soniq.music.core.theme.LiquidGlassBackdrop
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.core.util.FormatUtils
import com.soniq.music.domain.model.PlaybackSnapshot
import com.soniq.music.domain.model.RepeatMode
import com.soniq.music.ui.components.AudioVisualizerBars
import com.soniq.music.ui.components.SleepTimerSheet
import com.soniq.music.ui.components.SoniqArtwork

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    snapshot: PlaybackSnapshot,
    visualizerLevels: List<Float>,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onShare: () -> Unit
) {
    val palette = LocalSoniqGlass.current
    val track = snapshot.currentTrack
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }

    val progress = if (isDragging) dragProgress else if (snapshot.durationMs > 0L) {
        (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = palette.textPrimary, modifier = Modifier.size(30.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Now Playing", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Text(
                        track?.providerName ?: "SONIQ",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = palette.textPrimary)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Large swipeable artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .aspectRatio(1f)
                    .pointerInput(track?.id) {
                        var dragSum = 0f
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragSum < -110f) onNext()
                                else if (dragSum > 110f) onPrevious()
                                dragSum = 0f
                            },
                            onHorizontalDrag = { _, dragAmount -> dragSum += dragAmount }
                        )
                    }
            ) {
                AnimatedContent(
                    targetState = track?.artworkUri to track?.title,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "artworkTransition"
                ) { (artUri, title) ->
                    SoniqArtwork(
                        artworkUri = artUri,
                        contentDescription = title,
                        cornerRadius = 30.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            AudioVisualizerBars(
                levels = visualizerLevels,
                isPlaying = snapshot.isPlaying,
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .height(28.dp)
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track?.title ?: "Nothing Playing",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (track != null) "${track.artist} · ${track.album}" else "Pick a track to begin",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (track?.isFavorite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (track?.isFavorite == true) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            if (snapshot.errorMessage != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = snapshot.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.danger,
                    maxLines = 2
                )
            }

            Spacer(Modifier.height(12.dp))

            Slider(
                value = progress,
                onValueChange = {
                    isDragging = true
                    dragProgress = it
                },
                onValueChangeFinished = {
                    isDragging = false
                    onSeekTo((dragProgress * snapshot.durationMs).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = palette.divider
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    FormatUtils.formatDuration(if (isDragging) (dragProgress * snapshot.durationMs).toLong() else snapshot.positionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                Text(
                    FormatUtils.formatRemainingTime(snapshot.positionMs, snapshot.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (snapshot.shuffleEnabled) palette.accent else palette.textMuted
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(54.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = palette.textPrimary, modifier = Modifier.size(36.dp))
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = if (palette.isDark) Color(0xFF0A0714) else Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(54.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = palette.textPrimary, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = onCycleRepeat) {
                    val icon = if (snapshot.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                    val tint = if (snapshot.repeatMode != RepeatMode.OFF) palette.accent else palette.textMuted
                    Icon(icon, contentDescription = "Repeat", tint = tint)
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(cornerRadius = 20.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenLyrics) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics", tint = palette.textPrimary)
                }
                IconButton(onClick = onOpenEqualizer) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = "Equalizer", tint = palette.textPrimary)
                }
                Box {
                    IconButton(onClick = { showSpeedMenu = true }) {
                        Icon(Icons.Rounded.Speed, contentDescription = "Speed", tint = palette.textPrimary)
                    }
                    DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            DropdownMenuItem(
                                text = { Text("${speed}x") },
                                onClick = {
                                    onSetSpeed(speed)
                                    showSpeedMenu = false
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = { showSleepSheet = true }) {
                    Icon(
                        Icons.Rounded.Bedtime,
                        contentDescription = "Sleep timer",
                        tint = if (snapshot.sleepTimer.isActive) palette.accent else palette.textPrimary
                    )
                }
                IconButton(onClick = { showQueueSheet = true }) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = palette.textPrimary)
                }
            }
        }
    }

    if (showSleepSheet) {
        SleepTimerSheet(
            activeRemainingMs = snapshot.sleepTimer.remainingMs,
            onSelectMinutes = onStartSleepTimer,
            onCancelTimer = onCancelSleepTimer,
            onDismiss = { showSleepSheet = false }
        )
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = if (palette.isDark) Color(0xFF141024) else Color.White
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    "Up Next (${snapshot.queue.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                LazyColumn {
                    itemsIndexed(snapshot.queue, key = { idx, t -> "q_${idx}_${t.id}" }) { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpToQueueIndex(idx) }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SoniqArtwork(item.artworkUri, item.title, Modifier.size(44.dp), cornerRadius = 10.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    color = if (idx == snapshot.currentIndex) palette.accent else palette.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(item.artist, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            }
                            IconButton(onClick = { onRemoveFromQueue(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = palette.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
