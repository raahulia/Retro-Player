package com.example.playback

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.audiofx.RetroAudioEffectsEngine
import com.example.core.model.RepeatModeOption
import com.example.core.model.Track
import com.example.data.MusicRepository
import com.example.data.PreferencesRepository
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val isConnected: Boolean = false,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

class PlaybackController(
    private val context: Context,
    private val musicRepository: MusicRepository,
    private val preferencesRepository: PreferencesRepository,
    private val effectsEngine: RetroAudioEffectsEngine,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private val currentTracks = mutableListOf<Track>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromController()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            syncFromController()
            persistQueueSnapshot()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncFromController()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromController()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Playback failed for this track.",
                )
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, RetroMediaService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    _state.update { it.copy(isConnected = true) }
                    scope.launch {
                        applyInitialDefaultsAndRestore(controller)
                    }
                    startPositionTicker()
                }.onFailure { err ->
                    _state.update { it.copy(errorMessage = err.localizedMessage) }
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    private suspend fun applyInitialDefaultsAndRestore(controller: MediaController) {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (controller.mediaItemCount == 0) {
            controller.shuffleModeEnabled = prefs.defaultShuffle
            controller.repeatMode = repeatOptionToMedia3(prefs.defaultRepeat)
            controller.setPlaybackSpeed(prefs.playbackSpeed)

            val (savedTracks, indexAndPos) = musicRepository.restoreSavedQueue()
            if (savedTracks.isNotEmpty()) {
                val filtered = if (prefs.offlineMode) savedTracks.filter { it.isOfflineAvailable } else savedTracks
                if (filtered.isNotEmpty()) {
                    currentTracks.clear()
                    currentTracks.addAll(filtered)
                    val idx = indexAndPos.first.coerceIn(0, filtered.lastIndex)
                    val pos = indexAndPos.second.coerceAtLeast(0L)
                    controller.setMediaItems(
                        filtered.map { RetroMediaService.trackToMediaItem(it) },
                        idx,
                        pos,
                    )
                    controller.prepare()
                }
            }
        } else {
            rebuildCurrentTracksFromPlayer(controller)
        }
        syncFromController()
    }

    private suspend fun rebuildCurrentTracksFromPlayer(controller: MediaController) {
        val allMap = musicRepository.allSongs.first().associateBy { it.id }
        currentTracks.clear()
        for (i in 0 until controller.mediaItemCount) {
            val id = controller.getMediaItemAt(i).mediaId
            allMap[id]?.let { currentTracks += it }
        }
    }

    fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
        scope.launch {
            musicRepository.cacheOnlineTracks(queue.ifEmpty { listOf(track) })
            val finalQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
            val startIndex = finalQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            setQueueAndPlay(finalQueue, startIndex)
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        scope.launch {
            musicRepository.cacheOnlineTracks(tracks)
            val ordered = if (shuffle) tracks.shuffled() else tracks
            mediaController?.shuffleModeEnabled = shuffle
            setQueueAndPlay(ordered, startIndex.coerceIn(0, ordered.lastIndex))
        }
    }

    private fun setQueueAndPlay(tracks: List<Track>, startIndex: Int) {
        val controller = mediaController ?: return
        currentTracks.clear()
        currentTracks.addAll(tracks)
        val mediaItems = tracks.map { RetroMediaService.trackToMediaItem(it) }
        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()
        _state.update { it.copy(errorMessage = null) }
        syncFromController()
        persistQueueSnapshot()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                controller.prepare()
            }
            controller.play()
        }
        effectsEngine.refreshSystemAudioState()
    }

    fun seekToFraction(fraction: Float) {
        val controller = mediaController ?: return
        val duration = controller.duration.coerceAtLeast(0L)
        if (duration > 0L) {
            controller.seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
            syncFromController()
        }
    }

    fun seekToMs(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        syncFromController()
    }

    fun next() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekTo(0, 0L)
        }
    }

    fun previous() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        val next = !controller.shuffleModeEnabled
        controller.shuffleModeEnabled = next
        scope.launch { preferencesRepository.setDefaultShuffle(next) }
        syncFromController()
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val nextOption = when (media3ToRepeatOption(controller.repeatMode)) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        controller.repeatMode = repeatOptionToMedia3(nextOption)
        scope.launch { preferencesRepository.setDefaultRepeat(nextOption) }
        syncFromController()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mediaController?.setPlaybackSpeed(clamped)
        scope.launch { preferencesRepository.setPlaybackSpeed(clamped) }
        syncFromController()
    }

    fun addToQueueNext(track: Track) {
        scope.launch {
            musicRepository.cacheOnlineTracks(listOf(track))
            val controller = mediaController ?: return@launch
            if (currentTracks.isEmpty()) {
                setQueueAndPlay(listOf(track), 0)
                return@launch
            }
            val insertAt = (controller.currentMediaItemIndex + 1).coerceIn(0, currentTracks.size)
            currentTracks.add(insertAt, track)
            controller.addMediaItem(insertAt, RetroMediaService.trackToMediaItem(track))
            syncFromController()
            persistQueueSnapshot()
        }
    }

    fun addToQueueEnd(track: Track) {
        scope.launch {
            musicRepository.cacheOnlineTracks(listOf(track))
            val controller = mediaController ?: return@launch
            if (currentTracks.isEmpty()) {
                setQueueAndPlay(listOf(track), 0)
                return@launch
            }
            currentTracks.add(track)
            controller.addMediaItem(RetroMediaService.trackToMediaItem(track))
            syncFromController()
            persistQueueSnapshot()
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in currentTracks.indices) {
            controller.seekTo(index, 0L)
            if (!controller.isPlaying) {
                controller.prepare()
                controller.play()
            }
            syncFromController()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        if (fromIndex !in currentTracks.indices || toIndex !in currentTracks.indices || fromIndex == toIndex) return
        val item = currentTracks.removeAt(fromIndex)
        currentTracks.add(toIndex, item)
        controller.moveMediaItem(fromIndex, toIndex)
        syncFromController()
        persistQueueSnapshot()
    }

    fun removeQueueItem(index: Int) {
        val controller = mediaController ?: return
        if (index !in currentTracks.indices) return
        currentTracks.removeAt(index)
        controller.removeMediaItem(index)
        syncFromController()
        persistQueueSnapshot()
    }

    fun clearUpNext() {
        val controller = mediaController ?: return
        val curIdx = controller.currentMediaItemIndex
        if (curIdx < 0 || currentTracks.isEmpty()) {
            clearAllQueue()
            return
        }
        val current = currentTracks[curIdx]
        if (currentTracks.size > curIdx + 1) {
            controller.removeMediaItems(curIdx + 1, currentTracks.size)
            val kept = currentTracks.subList(0, curIdx + 1).toList()
            currentTracks.clear()
            currentTracks.addAll(kept)
            if (currentTracks.lastOrNull()?.id != current.id) {
                currentTracks.add(current)
            }
        }
        syncFromController()
        persistQueueSnapshot()
    }

    fun clearAllQueue() {
        val controller = mediaController ?: return
        currentTracks.clear()
        controller.clearMediaItems()
        controller.stop()
        syncFromController()
        persistQueueSnapshot()
    }

    fun shuffleUpNext() {
        val controller = mediaController ?: return
        val curIdx = controller.currentMediaItemIndex
        if (curIdx !in currentTracks.indices || currentTracks.size - curIdx <= 2) return
        val prefix = currentTracks.subList(0, curIdx + 1).toList()
        val upNext = currentTracks.subList(curIdx + 1, currentTracks.size).shuffled()
        val newQueue = prefix + upNext
        val pos = controller.currentPosition
        val wasPlaying = controller.isPlaying
        currentTracks.clear()
        currentTracks.addAll(newQueue)
        controller.setMediaItems(newQueue.map { RetroMediaService.trackToMediaItem(it) }, curIdx, pos)
        controller.prepare()
        if (wasPlaying) controller.play()
        syncFromController()
        persistQueueSnapshot()
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun refreshTrackMetadataInQueue(updatedTracks: List<Track>) {
        if (currentTracks.isEmpty()) return
        val map = updatedTracks.associateBy { it.id }
        var changed = false
        for (i in currentTracks.indices) {
            val fresh = map[currentTracks[i].id]
            if (fresh != null && fresh != currentTracks[i]) {
                currentTracks[i] = fresh
                changed = true
            }
        }
        if (changed) syncFromController()
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                mediaController?.let { controller ->
                    if (controller.isPlaying || controller.playbackState == Player.STATE_BUFFERING) {
                        syncFromController()
                    }
                }
                delay(400L)
            }
        }
    }

    private fun syncFromController() {
        val controller = mediaController ?: return
        val idx = controller.currentMediaItemIndex
        val track = currentTracks.getOrNull(idx)
        val rawDuration = controller.duration.takeIf { it > 0L } ?: (track?.durationMs ?: 0L)
        val pos = controller.currentPosition.coerceIn(0L, rawDuration.coerceAtLeast(0L))

        _state.update {
            it.copy(
                isConnected = true,
                queue = currentTracks.toList(),
                currentIndex = idx,
                currentTrack = track,
                isPlaying = controller.isPlaying,
                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                positionMs = pos,
                durationMs = rawDuration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = media3ToRepeatOption(controller.repeatMode),
                playbackSpeed = controller.playbackParameters.speed,
            )
        }
    }

    private fun persistQueueSnapshot() {
        val snapshot = currentTracks.toList()
        val idx = mediaController?.currentMediaItemIndex ?: 0
        val pos = mediaController?.currentPosition ?: 0L
        scope.launch(Dispatchers.IO) {
            musicRepository.saveQueue(snapshot, idx, pos)
        }
    }

    private fun repeatOptionToMedia3(option: RepeatModeOption): Int = when (option) {
        RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
        RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
        RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun media3ToRepeatOption(mode: Int): RepeatModeOption = when (mode) {
        Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
        Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
        else -> RepeatModeOption.OFF
    }

    fun release() {
        positionTickerJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
