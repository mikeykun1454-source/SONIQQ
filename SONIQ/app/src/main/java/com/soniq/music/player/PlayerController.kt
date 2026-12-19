package com.soniq.music.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.soniq.music.domain.model.PlaybackSnapshot
import com.soniq.music.domain.model.RepeatMode
import com.soniq.music.domain.model.SleepTimerState
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.model.TrackSource
import com.soniq.music.domain.repository.MusicRepository
import com.soniq.music.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlayerController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository,
    private val settingsRepository: SettingsRepository,
    private val audioEffectsManager: AudioEffectsManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private val trackRegistry = mutableMapOf<String, Track>()
    private var currentQueue: MutableList<Track> = mutableListOf()

    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private var crossfadeMs: Int = 0

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying, errorMessage = null) }
            if (isPlaying) startPositionTicker() else stopPositionTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update { it.copy(isBuffering = buffering) }
            if (playbackState == Player.STATE_READY) {
                syncSnapshot()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId
            val track = id?.let { trackRegistry[it] }
            if (track != null) {
                scope.launch {
                    musicRepository.recordPlay(track)
                    settingsRepository.setLastPlayed(track.id, 0L)
                }
            }
            if (crossfadeMs > 0) {
                runFadeIn(crossfadeMs)
            }
            syncSnapshot()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode.toDomainRepeat()) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Playback error: ${error.localizedMessage ?: "Unsupported format or unreachable stream"}"
                )
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, SoniqPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val controller = future.get()
                mediaController = controller
                controller.addListener(listener)
                syncSnapshot()
                if (controller.isPlaying) startPositionTicker()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
        connect()
        val effectiveQueue = if (queue.isNotEmpty() && queue.any { it.id == track.id }) {
            queue
        } else {
            listOf(track)
        }
        currentQueue = effectiveQueue.toMutableList()
        effectiveQueue.forEach { trackRegistry[it.id] = it }

        val startIndex = effectiveQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val mediaItems = effectiveQueue.map { it.toMediaItem() }

        mediaController?.let { controller ->
            controller.setMediaItems(mediaItems, startIndex, 0L)
            controller.prepare()
            controller.play()
        } ?: run {
            _state.update {
                it.copy(
                    currentTrack = track,
                    queue = effectiveQueue,
                    currentIndex = startIndex,
                    errorMessage = null
                )
            }
        }
        scope.launch {
            musicRepository.recordPlay(track)
            settingsRepository.setLastPlayed(track.id, 0L)
        }
    }

    fun playNext(track: Track) {
        trackRegistry[track.id] = track
        val controller = mediaController ?: return
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
        controller.addMediaItem(insertIndex, track.toMediaItem())
        if (insertIndex <= currentQueue.size) currentQueue.add(insertIndex, track)
        syncSnapshot()
    }

    fun addToQueue(track: Track) {
        trackRegistry[track.id] = track
        val controller = mediaController ?: return
        controller.addMediaItem(track.toMediaItem())
        currentQueue.add(track)
        syncSnapshot()
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.removeMediaItem(index)
            if (index in currentQueue.indices) currentQueue.removeAt(index)
            syncSnapshot()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        if (fromIndex in 0 until controller.mediaItemCount && toIndex in 0 until controller.mediaItemCount) {
            controller.moveMediaItem(fromIndex, toIndex)
            if (fromIndex in currentQueue.indices && toIndex in currentQueue.indices) {
                val moved = currentQueue.removeAt(fromIndex)
                currentQueue.add(toIndex, moved)
            }
            syncSnapshot()
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun next() {
        mediaController?.seekToNextMediaItem()
    }

    fun previous() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 4_000L) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        _state.update { it.copy(shuffleEnabled = controller.shuffleModeEnabled) }
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val next = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = next
        _state.update { it.copy(repeatMode = next.toDomainRepeat()) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.0f)
        mediaController?.playbackParameters = PlaybackParameters(safe)
        _state.update { it.copy(playbackSpeed = safe) }
    }

    fun setCrossfadeDuration(ms: Int) {
        crossfadeMs = ms.coerceIn(0, 12000)
    }

    fun setVolumeNormalization(enabled: Boolean) {
        audioEffectsManager.setLoudnessNormalization(enabled)
    }

    fun startSleepTimer(minutes: Int) {
        cancelSleepTimer()
        if (minutes <= 0) return
        val totalMs = minutes * 60_000L
        _state.update { it.copy(sleepTimer = SleepTimerState(true, totalMs, totalMs)) }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(1_000L)
                remaining -= 1_000L
                _state.update {
                    it.copy(sleepTimer = SleepTimerState(true, remaining.coerceAtLeast(0L), totalMs))
                }
            }
            mediaController?.pause()
            _state.update { it.copy(sleepTimer = SleepTimerState()) }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _state.update { it.copy(sleepTimer = SleepTimerState()) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun runFadeIn(durationMs: Int) {
        val controller = mediaController ?: return
        scope.launch {
            val steps = 12
            val stepDelay = (durationMs / steps).coerceAtLeast(25).toLong()
            for (i in 1..steps) {
                controller.volume = i / steps.toFloat()
                delay(stepDelay)
            }
            controller.volume = 1f
        }
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            var ticks = 0
            while (isActive) {
                val c = mediaController
                if (c != null) {
                    val pos = c.currentPosition.coerceAtLeast(0L)
                    val dur = c.duration.takeIf { it > 0L } ?: _state.value.currentTrack?.durationMs ?: 0L
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    ticks++
                    if (ticks % 20 == 0) {
                        _state.value.currentTrack?.id?.let { id ->
                            settingsRepository.setLastPlayed(id, pos)
                        }
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun syncSnapshot() {
        val c = mediaController ?: return
        val idx = c.currentMediaItemIndex
        val activeItem = c.currentMediaItem
        val resolvedTrack = activeItem?.mediaId?.let { trackRegistry[it] } ?: activeItem?.toFallbackTrack()
        val dur = c.duration.takeIf { it > 0L } ?: resolvedTrack?.durationMs ?: 0L

        _state.update {
            it.copy(
                currentTrack = resolvedTrack,
                queue = currentQueue.toList(),
                currentIndex = idx,
                isPlaying = c.isPlaying,
                positionMs = c.currentPosition.coerceAtLeast(0L),
                durationMs = dur,
                shuffleEnabled = c.shuffleModeEnabled,
                repeatMode = c.repeatMode.toDomainRepeat(),
                playbackSpeed = c.playbackParameters.speed
            )
        }
    }

    fun release() {
        stopPositionTicker()
        cancelSleepTimer()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun Int.toDomainRepeat(): RepeatMode = when (this) {
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        else -> RepeatMode.OFF
    }

    private fun Track.toMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putString("source", source.name)
            putString("providerName", providerName.orEmpty())
        }
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(contentUri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(artworkUri?.let { Uri.parse(it) })
                    .setExtras(extras)
                    .build()
            )
            .build()
    }

    private fun MediaItem.toFallbackTrack(): Track {
        val meta = mediaMetadata
        val sourceStr = meta.extras?.getString("source")
        return Track(
            id = mediaId,
            title = meta.title?.toString() ?: "Unknown",
            artist = meta.artist?.toString() ?: "Unknown Artist",
            album = meta.albumTitle?.toString() ?: "Unknown Album",
            contentUri = localConfiguration?.uri?.toString().orEmpty(),
            artworkUri = meta.artworkUri?.toString(),
            source = if (sourceStr == TrackSource.ONLINE.name) TrackSource.ONLINE else TrackSource.LOCAL,
            providerName = meta.extras?.getString("providerName")
        )
    }
}
