package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.MusicRepository
import com.example.domain.model.RepeatModeState
import com.example.domain.model.Track
import com.google.common.util.concurrent.ListenableFuture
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

data class PlaybackUiState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = 0,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.ALL,
    val volume: Float = 0.85f,
    val errorMessage: String? = null
)

class PlaybackManager(
    private val context: Context,
    private val repository: MusicRepository,
    private val prefs: UserPreferencesRepository,
    private val audioAnalyzer: RetroBeatAudioAnalyzer,
    val audioEffects: RetroBeatAudioEffects
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var toneGenerator: ToneGenerator? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    val analysisFlow = audioAnalyzer.analysis

    private var trackLookup: Map<String, Track> = emptyMap()
    private var pendingRestoreTrackId: String? = null
    private var pendingRestorePositionMs: Long = 0L

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, RetroBeatPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val mediaController = future.get()
                controller = mediaController
                attachListener(mediaController)
                syncVolumeFromSystem()
                applyPlayerModes()
                maybeRestorePendingQueue()
                startProgressLoop()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun attachListener(player: MediaController) {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying, errorMessage = if (isPlaying) null else it.errorMessage) }
                if (!isPlaying) {
                    persistCurrentPosition()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.update {
                    it.copy(
                        isBuffering = playbackState == Player.STATE_BUFFERING,
                        durationMs = player.duration.takeIf { d -> d > 0 } ?: it.currentTrack?.durationMs ?: 0L
                    )
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = player.currentMediaItemIndex
                val track = _state.value.queue.getOrNull(idx)
                    ?: mediaItem?.mediaId?.let { trackLookup[it] }
                _state.update {
                    it.copy(
                        currentIndex = idx.coerceAtLeast(0),
                        currentTrack = track,
                        durationMs = player.duration.takeIf { d -> d > 0 } ?: track?.durationMs ?: 0L,
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        errorMessage = null
                    )
                }
                if (track != null) {
                    scope.launch {
                        repository.recordPlayback(track.id, 0L)
                        prefs.setLastPlayback(track.id, 0L)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        errorMessage = "Playback failed: ${error.localizedMessage ?: "unsupported audio file"}"
                    )
                }
            }
        })
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var persistTick = 0
            while (isActive) {
                val p = controller
                if (p != null) {
                    val pos = p.currentPosition.coerceAtLeast(0L)
                    val dur = p.duration.takeIf { it > 0 } ?: _state.value.currentTrack?.durationMs ?: 0L
                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            isPlaying = p.isPlaying
                        )
                    }
                    if (!p.isPlaying) {
                        audioAnalyzer.decayToIdle()
                    }
                    persistTick++
                    if (p.isPlaying && persistTick >= 20) {
                        persistTick = 0
                        persistCurrentPosition()
                    }
                }
                delay(120L)
            }
        }
    }

    fun updateAvailableTracks(tracks: List<Track>, restoreTrackId: String?, restorePosMs: Long) {
        trackLookup = tracks.associateBy { it.id }
        val currentQueue = _state.value.queue
        if (currentQueue.isEmpty() && tracks.isNotEmpty()) {
            val targetIdx = restoreTrackId?.let { id -> tracks.indexOfFirst { it.id == id } }?.takeIf { it >= 0 } ?: 0
            pendingRestoreTrackId = restoreTrackId
            pendingRestorePositionMs = restorePosMs
            _state.update {
                it.copy(
                    queue = tracks,
                    currentIndex = targetIdx,
                    currentTrack = tracks[targetIdx],
                    durationMs = tracks[targetIdx].durationMs,
                    positionMs = restorePosMs
                )
            }
            maybeRestorePendingQueue()
        }
    }

    private fun maybeRestorePendingQueue() {
        val player = controller ?: return
        val q = _state.value.queue
        if (q.isEmpty() || player.mediaItemCount > 0) return
        val startIdx = _state.value.currentIndex.coerceIn(0, q.lastIndex)
        player.setMediaItems(q.map(::toMediaItem), startIdx, pendingRestorePositionMs.coerceAtLeast(0L))
        player.prepare()
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0, autoPlay: Boolean = true) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        val selected = tracks[safeIdx]
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIdx,
                currentTrack = selected,
                durationMs = selected.durationMs,
                positionMs = 0L,
                errorMessage = null
            )
        }
        val player = controller
        if (player != null) {
            player.setMediaItems(tracks.map(::toMediaItem), safeIdx, 0L)
            player.prepare()
            if (autoPlay) player.play()
        } else {
            connect()
            pendingRestoreTrackId = selected.id
            pendingRestorePositionMs = 0L
        }
        scope.launch {
            repository.recordPlayback(selected.id, 0L)
            prefs.setLastPlayback(selected.id, 0L)
        }
    }

    fun togglePlayPause() {
        val player = controller ?: run {
            connect()
            return
        }
        if (player.mediaItemCount == 0 && _state.value.queue.isNotEmpty()) {
            playQueue(_state.value.queue, _state.value.currentIndex, true)
            return
        }
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = clamped) }
        controller?.seekTo(clamped)
    }

    fun nextTrack() {
        val player = controller ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        } else if (_state.value.queue.isNotEmpty()) {
            player.seekTo(0, 0L)
        }
    }

    fun previousTrack() {
        val player = controller ?: return
        if (player.currentPosition > 3000L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else if (_state.value.queue.isNotEmpty()) {
            player.seekTo(_state.value.queue.lastIndex, 0L)
        }
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        _state.update { it.copy(shuffleEnabled = next) }
        controller?.shuffleModeEnabled = next
        scope.launch { prefs.setPlaybackModes(_state.value.repeatMode, next) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        applyPlayerModes()
        scope.launch { prefs.setPlaybackModes(next, _state.value.shuffleEnabled) }
    }

    fun restoreModes(repeat: RepeatModeState, shuffle: Boolean) {
        _state.update { it.copy(repeatMode = repeat, shuffleEnabled = shuffle) }
        applyPlayerModes()
    }

    private fun applyPlayerModes() {
        val player = controller ?: return
        player.shuffleModeEnabled = _state.value.shuffleEnabled
        player.repeatMode = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun addToQueue(track: Track) {
        val currentQueue = _state.value.queue
        if (currentQueue.isEmpty()) {
            playQueue(listOf(track), 0, true)
            return
        }
        val updated = currentQueue + track
        _state.update { it.copy(queue = updated) }
        controller?.addMediaItem(toMediaItem(track))
    }

    fun playNext(track: Track) {
        val currentQueue = _state.value.queue
        if (currentQueue.isEmpty()) {
            playQueue(listOf(track), 0, true)
            return
        }
        val insertIdx = (_state.value.currentIndex + 1).coerceAtMost(currentQueue.size)
        val updated = currentQueue.toMutableList().apply { add(insertIdx, track) }
        _state.update { it.copy(queue = updated) }
        controller?.addMediaItem(insertIdx, toMediaItem(track))
    }

    fun removeFromQueue(index: Int) {
        val currentQueue = _state.value.queue
        if (index !in currentQueue.indices || currentQueue.size <= 1) return
        val updated = currentQueue.toMutableList().apply { removeAt(index) }
        val nextIndex = if (index < _state.value.currentIndex) _state.value.currentIndex - 1
        else _state.value.currentIndex.coerceAtMost(updated.lastIndex)
        _state.update {
            it.copy(
                queue = updated,
                currentIndex = nextIndex,
                currentTrack = updated.getOrNull(nextIndex)
            )
        }
        controller?.removeMediaItem(index)
    }

    fun jumpToQueueIndex(index: Int) {
        val q = _state.value.queue
        if (index !in q.indices) return
        controller?.let {
            it.seekTo(index, 0L)
            it.play()
        } ?: playQueue(q, index, true)
    }

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _state.update { it.copy(volume = clamped) }
        controller?.volume = clamped
        audioManager?.let { am ->
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (maxVol > 0) {
                runCatching {
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (clamped * maxVol).toInt(), 0)
                }
            }
        }
    }

    fun syncVolumeFromSystem() {
        audioManager?.let { am ->
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            _state.update { it.copy(volume = (cur.toFloat() / maxVol).coerceIn(0f, 1f)) }
        }
    }

    fun playWheelTickSound() {
        runCatching {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_SYSTEM, 22).also {
                toneGenerator = it
            }
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 12)
        }
    }

    fun dismissError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun persistCurrentPosition() {
        val track = _state.value.currentTrack ?: return
        val pos = _state.value.positionMs
        scope.launch {
            prefs.setLastPlayback(track.id, pos)
            repository.updateTrackPosition(track.id, pos)
        }
    }

    private fun toMediaItem(track: Track): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setGenre(track.genre)
            .setTrackNumber(track.trackNumber)
            .setArtworkUri(track.albumArtUri?.let(Uri::parse))
            .build()

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(Uri.parse(track.uriString))
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        progressJob?.cancel()
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
