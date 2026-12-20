package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.RetroBeatApp
import com.example.data.audio.LocalMusicScanner
import com.example.data.prefs.RetroBeatPreferences
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.AudioAnalysisFrame
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.EqualizerState
import com.example.domain.model.LibraryTab
import com.example.domain.model.LyricLine
import com.example.domain.model.Playlist
import com.example.domain.model.RetroRoute
import com.example.domain.model.SortOrder
import com.example.domain.model.Track
import com.example.domain.model.VisualizerMode
import com.example.playback.PlaybackUiState
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.FontStylePreset
import com.example.ui.theme.PlayerSkin
import com.example.ui.theme.WheelSkin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryStats(
    val totalTracks: Int = 0,
    val totalAlbums: Int = 0,
    val totalArtists: Int = 0,
    val totalPlaylists: Int = 0,
    val totalFavorites: Int = 0,
    val totalDurationMs: Long = 0L,
    val localDeviceTracks: Int = 0
)

class RetroBeatViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RetroBeatApp
    private val repository = app.repository
    private val prefsRepo = app.preferences
    private val playback = app.playbackManager

    // Navigation backstack (MENU button on click wheel & BackHandler pop this cleanly!)
    private val _backStack = MutableStateFlow<List<RetroRoute>>(listOf(RetroRoute.Home))
    val backStack: StateFlow<List<RetroRoute>> = _backStack.asStateFlow()

    val currentRoute: StateFlow<RetroRoute> = _backStack
        .map { it.lastOrNull() ?: RetroRoute.Home }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RetroRoute.Home)

    val preferences: StateFlow<RetroBeatPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RetroBeatPreferences())

    val playbackState: StateFlow<PlaybackUiState> = playback.state
    val audioAnalysis: StateFlow<AudioAnalysisFrame> = playback.analysisFlow
    val equalizerState: StateFlow<EqualizerState> = playback.audioEffects.state
    val isScanning: StateFlow<Boolean> = repository.isScanning

    val allTracks: StateFlow<List<Track>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = repository.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = repository.artists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<String>> = repository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val recentTracks: StateFlow<List<Track>> = combine(
        repository.recentHistory,
        repository.allTracks
    ) { history, tracks ->
        val byId = tracks.associateBy { it.id }
        history.mapNotNull { byId[it.trackId] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryStats: StateFlow<LibraryStats> = combine(
        allTracks, albums, artists, playlists, favoriteIds
    ) { tracks, albs, arts, pls, favs ->
        LibraryStats(
            totalTracks = tracks.size,
            totalAlbums = albs.size,
            totalArtists = arts.size,
            totalPlaylists = pls.size,
            totalFavorites = favs.size,
            totalDurationMs = tracks.sumOf { it.durationMs },
            localDeviceTracks = tracks.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryStats())

    // Search & Sorting
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.TITLE)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _activeLibraryTab = MutableStateFlow(LibraryTab.SONGS)
    val activeLibraryTab: StateFlow<LibraryTab> = _activeLibraryTab.asStateFlow()

    // Permissions & Boot State
    private val _hasAudioPermission = MutableStateFlow(false)
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _permissionDeniedOnce = MutableStateFlow(false)
    val permissionDeniedOnce: StateFlow<Boolean> = _permissionDeniedOnce.asStateFlow()

    private var scanJob: Job? = null
    private var lastAutoScanMs: Long = 0L

    private val _showBootOverlay = MutableStateFlow(true)
    val showBootOverlay: StateFlow<Boolean> = _showBootOverlay.asStateFlow()

    // Lyrics & Dynamic Artwork Color
    private val _currentLyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val currentLyrics: StateFlow<List<LyricLine>> = _currentLyrics.asStateFlow()

    private val _dynamicArtworkColor = MutableStateFlow<Color?>(null)
    val dynamicArtworkColor: StateFlow<Color?> = _dynamicArtworkColor.asStateFlow()

    // Status snackbar/toast message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Quick wheel-selected index for tactile scrolling inside Now Playing / lists
    private val _wheelHighlightedIndex = MutableStateFlow(0)
    val wheelHighlightedIndex: StateFlow<Int> = _wheelHighlightedIndex.asStateFlow()

    init {
        playback.connect()
        viewModelScope.launch {
            val savedPrefs = prefsRepo.preferences.first()
            _showBootOverlay.value = savedPrefs.bootAnimationEnabled && !savedPrefs.reducedMotion
            playback.restoreModes(savedPrefs.repeatMode, savedPrefs.shuffleEnabled)
            playback.audioEffects.restoreFromPrefs(
                enabled = savedPrefs.eqEnabled,
                preset = savedPrefs.eqPreset,
                customCsv = savedPrefs.eqCustomBandsCsv,
                bass = savedPrefs.bassBoostStrength,
                virt = savedPrefs.virtualizerStrength,
                treble = savedPrefs.trebleBoost,
                balance = savedPrefs.balance
            )
            repository.purgeLegacyDemoArtifacts()
            val tracks = repository.allTracks.first()
            if (tracks.isNotEmpty()) {
                playback.updateAvailableTracks(tracks, savedPrefs.lastTrackId, savedPrefs.lastPositionMs)
            }
        }

        // Update lyrics and dynamic color whenever active track changes
        viewModelScope.launch {
            playback.state
                .map { it.currentTrack }
                .distinctUntilChanged { a, b -> a?.id == b?.id }
                .collect { track ->
                    if (track != null) {
                        _currentLyrics.value = repository.loadLyrics(track)
                        _dynamicArtworkColor.value = LocalMusicScanner.extractAccentColor(app, track)
                    } else {
                        _currentLyrics.value = emptyList()
                        _dynamicArtworkColor.value = null
                    }
                }
        }
    }

    fun dismissBootOverlay() {
        _showBootOverlay.value = false
    }

    fun onAudioPermissionResult(granted: Boolean, userInitiated: Boolean = false) {
        val previouslyGranted = _hasAudioPermission.value
        _hasAudioPermission.value = granted
        if (granted) {
            _permissionDeniedOnce.value = false
            repository.startWatchingMediaStore {
                scheduleSilentAutoScan(debounceMs = 900L)
            }
            if (!previouslyGranted || userInitiated) {
                rescanLibrary(showFeedback = userInitiated)
            } else {
                scheduleSilentAutoScan(debounceMs = 250L)
            }
        } else {
            repository.stopWatchingMediaStore()
            if (userInitiated) {
                _permissionDeniedOnce.value = true
                showToast("Audio permission denied — tap Open Settings or Import Files")
            }
        }
    }

    fun onAppResumed(permissionCurrentlyGranted: Boolean) {
        if (permissionCurrentlyGranted) {
            val newlyGranted = !_hasAudioPermission.value
            _hasAudioPermission.value = true
            _permissionDeniedOnce.value = false
            repository.startWatchingMediaStore {
                scheduleSilentAutoScan(debounceMs = 900L)
            }
            val now = System.currentTimeMillis()
            if (newlyGranted || now - lastAutoScanMs > 4000L) {
                scheduleSilentAutoScan(debounceMs = 200L)
            }
        } else {
            _hasAudioPermission.value = false
            repository.stopWatchingMediaStore()
        }
    }

    private fun scheduleSilentAutoScan(debounceMs: Long) {
        if (!_hasAudioPermission.value) return
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            delay(debounceMs)
            rescanLibrary(showFeedback = false)
        }
    }

    fun rescanLibrary(showFeedback: Boolean = true) {
        viewModelScope.launch {
            lastAutoScanMs = System.currentTimeMillis()
            repository.scanLocalLibrary()
            val tracks = repository.allTracks.first()
            val savedPrefs = prefsRepo.preferences.first()
            playback.updateAvailableTracks(tracks, savedPrefs.lastTrackId, savedPrefs.lastPositionMs)
            val localCount = tracks.size
            if (showFeedback) {
                showToast(
                    if (localCount > 0) "Synced $localCount local audio file${if (localCount == 1) "" else "s"}"
                    else "No local audio files found on device"
                )
            } else if (localCount > 0 && lastAutoScanCount == 0) {
                showToast("Found $localCount local track${if (localCount == 1) "" else "s"}")
            }
            lastAutoScanCount = localCount
        }
    }

    private var lastAutoScanCount = 0

    override fun onCleared() {
        repository.stopWatchingMediaStore()
        super.onCleared()
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            uris.forEach { uri ->
                if (repository.importAudioUri(uri)) count++
            }
            if (count > 0) {
                showToast("Imported $count audio ${if (count == 1) "file" else "files"}")
            } else {
                showToast("Could not read selected audio file")
            }
        }
    }

    // Navigation
    fun navigate(route: RetroRoute) {
        if (route is RetroRoute.Library) {
            _activeLibraryTab.value = route.initialTab
        }
        _backStack.update { stack ->
            if (stack.lastOrNull() == route) stack
            else if (route is RetroRoute.Home) listOf(RetroRoute.Home)
            else if (route is RetroRoute.NowPlaying || route is RetroRoute.Visualizer || route is RetroRoute.Settings || route is RetroRoute.Library) {
                // Keep primary top-level jumps crisp without huge duplicate stacks
                val trimmed = stack.filterNot { it == route }
                trimmed + route
            } else {
                stack + route
            }
        }
    }

    fun popBack(): Boolean {
        val stack = _backStack.value
        return if (stack.size > 1) {
            _backStack.value = stack.dropLast(1)
            true
        } else {
            false
        }
    }

    fun setLibraryTab(tab: LibraryTab) {
        _activeLibraryTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    // Playback Controls
    fun playTrackList(tracks: List<Track>, index: Int = 0, openPlayer: Boolean = false) {
        playback.playQueue(tracks, index, autoPlay = true)
        if (openPlayer) navigate(RetroRoute.NowPlaying)
    }

    fun playAllShuffled(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        if (!playback.state.value.shuffleEnabled) playback.toggleShuffle()
        playback.playQueue(tracks.shuffled(), 0, autoPlay = true)
        navigate(RetroRoute.NowPlaying)
    }

    fun togglePlayPause() = playback.togglePlayPause()
    fun nextTrack() = playback.nextTrack()
    fun previousTrack() = playback.previousTrack()
    fun seekTo(ms: Long) = playback.seekTo(ms)
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()
    fun setVolume(fraction: Float) = playback.setVolume(fraction)
    fun addToQueue(track: Track) {
        playback.addToQueue(track)
        showToast("Added \"${track.title}\" to queue")
    }
    fun playNext(track: Track) {
        playback.playNext(track)
        showToast("Playing \"${track.title}\" next")
    }
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun jumpToQueueIndex(index: Int) = playback.jumpToQueueIndex(index)
    fun dismissPlaybackError() = playback.dismissError()

    fun onWheelStep(deltaSteps: Int) {
        if (deltaSteps == 0) return
        if (preferences.value.clickSoundEnabled) {
            playback.playWheelTickSound()
        }
        val state = playback.state.value
        val dur = state.durationMs
        if (currentRoute.value is RetroRoute.NowPlaying && dur > 0L) {
            // Smooth fine scrubbing with click wheel
            val stepMs = (dur / 60L).coerceIn(500L, 5000L) * deltaSteps
            playback.seekTo(state.positionMs + stepMs)
        } else {
            _wheelHighlightedIndex.update { (it + deltaSteps).coerceAtLeast(0) }
        }
    }

    fun onWheelVolumeStep(deltaSteps: Int) {
        if (deltaSteps == 0) return
        if (preferences.value.clickSoundEnabled) {
            playback.playWheelTickSound()
        }
        playback.setVolume(playback.state.value.volume + (deltaSteps * 0.04f))
    }

    // Favorites
    fun toggleFavorite(trackId: String) {
        val isFav = trackId in favoriteIds.value
        viewModelScope.launch {
            repository.toggleFavorite(trackId, isFav)
            showToast(if (isFav) "Removed from Favorites" else "Saved to Favorites")
        }
    }

    // Playlists
    fun createPlaylist(name: String, description: String = "", onCreated: (Long) -> Unit = {}) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(name, description)
            showToast("Created playlist \"$name\"")
            onCreated(id)
        }
    }

    fun renamePlaylist(id: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renamePlaylist(id, newName)
            showToast("Renamed playlist")
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(id)
            if (currentRoute.value == RetroRoute.PlaylistDetail(id)) popBack()
            showToast("Deleted playlist")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
            showToast("Added track to playlist")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun reorderPlaylist(playlistId: Long, orderedIds: List<String>) {
        viewModelScope.launch {
            repository.reorderPlaylist(playlistId, orderedIds)
        }
    }

    // Equalizer
    fun setEqEnabled(enabled: Boolean) {
        playback.audioEffects.setEnabled(enabled)
        persistEq()
    }

    fun applyEqPreset(preset: EqualizerPreset) {
        playback.audioEffects.applyPreset(preset, forceEnable = true)
        persistEq()
    }

    fun setEqBand(index: Int, levelMb: Int) {
        playback.audioEffects.setBandLevel(index, levelMb)
        persistEq()
    }

    fun setBassBoost(strength: Int) {
        playback.audioEffects.setBassBoost(strength)
        persistEq()
    }

    fun setVirtualizer(strength: Int) {
        playback.audioEffects.setVirtualizer(strength)
        persistEq()
    }

    fun setTrebleBoost(value: Float) {
        playback.audioEffects.setTrebleBoost(value)
        persistEq()
    }

    fun setBalance(value: Float) {
        playback.audioEffects.setBalance(value)
        persistEq()
    }

    private fun persistEq() {
        val eq = playback.audioEffects.state.value
        viewModelScope.launch {
            prefsRepo.setEqState(
                enabled = eq.isEnabled,
                preset = eq.preset,
                customBandsCsv = eq.bandLevelsMb.joinToString(","),
                bassBoost = eq.bassBoostStrength,
                virtualizer = eq.virtualizerStrength,
                treble = eq.trebleBoost,
                balance = eq.balance
            )
        }
    }

    // Customization Preferences
    fun setTheme(style: AppThemeStyle) = viewModelScope.launch { prefsRepo.setTheme(style) }
    fun setAccent(preset: AccentPreset, useCustom: Boolean = true) = viewModelScope.launch {
        prefsRepo.setAccent(preset, useCustom)
    }
    fun setWheelSkin(skin: WheelSkin) = viewModelScope.launch { prefsRepo.setWheelSkin(skin) }
    fun setPlayerSkin(skin: PlayerSkin) = viewModelScope.launch { prefsRepo.setPlayerSkin(skin) }
    fun setFontPreset(preset: FontStylePreset) = viewModelScope.launch { prefsRepo.setFontPreset(preset) }
    fun setDynamicArtworkBg(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDynamicArtworkBg(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    fun setClickSoundEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setClickSoundEnabled(enabled) }
    fun setBootAnimationEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setBootAnimationEnabled(enabled) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { prefsRepo.setReducedMotion(enabled) }
    fun setDeviceTiltEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDeviceTiltEnabled(enabled) }
    fun setShowVinylMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.setShowVinylMode(enabled) }
    fun setVisualizerMode(mode: VisualizerMode) = viewModelScope.launch { prefsRepo.setVisualizerMode(mode) }
    fun setVisualizerIntensity(value: Float) = viewModelScope.launch { prefsRepo.setVisualizerIntensity(value) }
    fun setUserDisplayName(name: String) = viewModelScope.launch { prefsRepo.setUserDisplayName(name) }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }
}
