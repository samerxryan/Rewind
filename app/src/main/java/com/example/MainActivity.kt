package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.RetroRoute
import com.example.ui.components.BootAnimationOverlay
import com.example.ui.components.FloatingMiniPlayer
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VisualizerScreen
import com.example.ui.state.RetroBeatViewModel
import com.example.ui.theme.LocalRetroBeatPalette
import com.example.ui.theme.RetroBeatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: RetroBeatViewModel = viewModel()
            RetroBeatRoot(vm)
        }
    }
}

private data class NavDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: RetroRoute,
    val testTag: String
)

@Composable
private fun RetroBeatRoot(vm: RetroBeatViewModel) {
    val context = LocalContext.current
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val currentRoute by vm.currentRoute.collectAsStateWithLifecycle()
    val playback by vm.playbackState.collectAsStateWithLifecycle()
    val analysis by vm.audioAnalysis.collectAsStateWithLifecycle()
    val eqState by vm.equalizerState.collectAsStateWithLifecycle()
    val allTracks by vm.allTracks.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val recentTracks by vm.recentTracks.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val stats by vm.libraryStats.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val sortOrder by vm.sortOrder.collectAsStateWithLifecycle()
    val activeLibraryTab by vm.activeLibraryTab.collectAsStateWithLifecycle()
    val isScanning by vm.isScanning.collectAsStateWithLifecycle()
    val hasAudioPermission by vm.hasAudioPermission.collectAsStateWithLifecycle()
    val showBoot by vm.showBootOverlay.collectAsStateWithLifecycle()
    val lyrics by vm.currentLyrics.collectAsStateWithLifecycle()
    val dynamicArtColor by vm.dynamicArtworkColor.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val permissionDeniedOnce by vm.permissionDeniedOnce.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var didPromptOnLaunch by remember { mutableStateOf(false) }

    val audioPermissionName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val openAppSettings = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val audioGranted = results[audioPermissionName] == true ||
            ContextCompat.checkSelfPermission(context, audioPermissionName) ==
            PackageManager.PERMISSION_GRANTED
        vm.onAudioPermissionResult(audioGranted, userInitiated = true)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.onAudioPermissionResult(granted, userInitiated = true)
    }

    val safImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        vm.importAudioFiles(uris)
    }

    // Automatically re-check permission & silently scan newly added phone audio on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(context, audioPermissionName) ==
                    PackageManager.PERMISSION_GRANTED
                vm.onAppResumed(granted)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Auto-request audio permission (+ notifications on Android 13+) right after boot overlay completes
    LaunchedEffect(showBoot) {
        if (!showBoot && !didPromptOnLaunch) {
            didPromptOnLaunch = true
            val missing = mutableListOf<String>()
            val audioGranted = ContextCompat.checkSelfPermission(context, audioPermissionName) ==
                PackageManager.PERMISSION_GRANTED
            if (audioGranted) {
                vm.onAudioPermissionResult(true, userInitiated = false)
            } else {
                missing.add(audioPermissionName)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val notifGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!notifGranted) {
                    missing.add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (missing.isNotEmpty()) {
                permissionsLauncher.launch(missing.toTypedArray())
            }
        }
    }

    // Surface snackbar toast messages
    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    LaunchedEffect(playback.errorMessage) {
        playback.errorMessage?.let { err ->
            snackbarHostState.showSnackbar(err)
            vm.dismissPlaybackError()
        }
    }

    val accentOverride = if (prefs.useCustomAccent) prefs.accentPreset.color else null

    RetroBeatTheme(
        themeStyle = prefs.themeStyle,
        accentOverride = accentOverride,
        dynamicArtworkColor = if (prefs.dynamicArtworkBg) dynamicArtColor else null,
        fontPreset = prefs.fontPreset
    ) {
        val palette = LocalRetroBeatPalette.current
        val bgGlowColor = if (prefs.dynamicArtworkBg) {
            dynamicArtColor ?: palette.accent
        } else {
            palette.accent
        }

        val navItems = remember {
            listOf(
                NavDestination("Home", Icons.Rounded.Home, Icons.Outlined.Home, RetroRoute.Home, "nav_home"),
                NavDestination("Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, RetroRoute.Library(), "nav_library"),
                NavDestination("Player", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle, RetroRoute.NowPlaying, "nav_player"),
                NavDestination("Visuals", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, RetroRoute.Visualizer, "nav_visuals"),
                NavDestination("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, RetroRoute.Settings, "nav_settings")
            )
        }

        val showChrome = currentRoute !is RetroRoute.NowPlaying

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            bgGlowColor.copy(alpha = if (prefs.dynamicArtworkBg) 0.16f else 0.08f),
                            palette.background.copy(alpha = 0.0f)
                        ),
                        radius = 1200f
                    )
                )
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (showChrome) 140.dp else 16.dp)
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "route_transition"
                    ) { route ->
                        when (route) {
                            is RetroRoute.Home -> HomeScreen(
                                userName = prefs.userDisplayName,
                                stats = stats,
                                playback = playback,
                                analysis = analysis,
                                allTracks = allTracks,
                                recentTracks = recentTracks,
                                albums = albums,
                                playlists = playlists,
                                favoriteIds = favoriteIds,
                                isScanning = isScanning,
                                onNavigate = vm::navigate,
                                onPlayTracks = vm::playTrackList,
                                onTogglePlayPause = vm::togglePlayPause,
                                onToggleFavorite = vm::toggleFavorite,
                                onPlayNext = vm::playNext,
                                onAddToQueue = vm::addToQueue,
                                onRescan = {
                                    if (hasAudioPermission) vm.rescanLibrary()
                                    else audioPermissionLauncher.launch(audioPermissionName)
                                }
                            )

                            is RetroRoute.NowPlaying -> NowPlayingScreen(
                                playback = playback,
                                analysis = analysis,
                                isFavorite = playback.currentTrack?.id?.let { it in favoriteIds } ?: false,
                                wheelSkin = prefs.wheelSkin,
                                playerSkin = prefs.playerSkin,
                                visualizerMode = prefs.visualizerMode,
                                hapticsEnabled = prefs.hapticsEnabled,
                                reducedMotion = prefs.reducedMotion,
                                tiltEnabled = prefs.deviceTiltEnabled,
                                onBack = { if (!vm.popBack()) vm.navigate(RetroRoute.Home) },
                                onTogglePlayPause = vm::togglePlayPause,
                                onPrev = vm::previousTrack,
                                onNext = vm::nextTrack,
                                onSeek = vm::seekTo,
                                onToggleShuffle = vm::toggleShuffle,
                                onCycleRepeat = vm::cycleRepeatMode,
                                onToggleFavorite = { playback.currentTrack?.id?.let(vm::toggleFavorite) },
                                onVolumeChange = vm::setVolume,
                                onWheelScroll = vm::onWheelStep,
                                onJumpQueue = vm::jumpToQueueIndex,
                                onRemoveQueue = vm::removeFromQueue,
                                onOpenEqualizer = { vm.navigate(RetroRoute.Equalizer) },
                                onOpenVisualizer = { vm.navigate(RetroRoute.Visualizer) },
                                onSelectVisualizerMode = vm::setVisualizerMode
                            )

                            is RetroRoute.Library -> LibraryScreen(
                                activeTab = activeLibraryTab,
                                searchQuery = searchQuery,
                                sortOrder = sortOrder,
                                hasAudioPermission = hasAudioPermission,
                                isScanning = isScanning,
                                permissionDeniedOnce = permissionDeniedOnce,
                                allTracks = allTracks,
                                albums = albums,
                                artists = artists,
                                playlists = playlists,
                                recentTracks = recentTracks,
                                favoriteIds = favoriteIds,
                                playback = playback,
                                onBack = { if (!vm.popBack()) vm.navigate(RetroRoute.Home) },
                                onSelectTab = vm::setLibraryTab,
                                onSearchChange = vm::setSearchQuery,
                                onSortChange = vm::setSortOrder,
                                onRequestPermission = { audioPermissionLauncher.launch(audioPermissionName) },
                                onOpenAppSettings = { openAppSettings() },
                                onRescan = {
                                    if (hasAudioPermission) vm.rescanLibrary(showFeedback = true)
                                    else audioPermissionLauncher.launch(audioPermissionName)
                                },
                                onImportFiles = { safImportLauncher.launch(arrayOf("audio/*")) },
                                onPlayTracks = vm::playTrackList,
                                onShuffleTracks = vm::playAllShuffled,
                                onToggleFavorite = vm::toggleFavorite,
                                onPlayNext = vm::playNext,
                                onAddToQueue = vm::addToQueue,
                                onCreatePlaylist = { n, d -> vm.createPlaylist(n, d) },
                                onAddTrackToPlaylist = vm::addTrackToPlaylist,
                                onNavigate = vm::navigate
                            )

                            is RetroRoute.AlbumDetail -> {
                                val album = albums.find { it.id == route.albumId }
                                if (album != null) {
                                    AlbumDetailScreen(
                                        album = album,
                                        playback = playback,
                                        favoriteIds = favoriteIds,
                                        onBack = { vm.popBack() },
                                        onPlayTracks = vm::playTrackList,
                                        onShuffleTracks = vm::playAllShuffled,
                                        onToggleFavorite = vm::toggleFavorite,
                                        onPlayNext = vm::playNext,
                                        onAddToQueue = vm::addToQueue
                                    )
                                } else {
                                    LaunchedEffect(Unit) { vm.popBack() }
                                }
                            }

                            is RetroRoute.ArtistDetail -> {
                                val artist = artists.find { it.name == route.artistName }
                                if (artist != null) {
                                    ArtistDetailScreen(
                                        artist = artist,
                                        playback = playback,
                                        favoriteIds = favoriteIds,
                                        onBack = { vm.popBack() },
                                        onNavigate = vm::navigate,
                                        onPlayTracks = vm::playTrackList,
                                        onShuffleTracks = vm::playAllShuffled,
                                        onToggleFavorite = vm::toggleFavorite,
                                        onPlayNext = vm::playNext,
                                        onAddToQueue = vm::addToQueue
                                    )
                                } else {
                                    LaunchedEffect(Unit) { vm.popBack() }
                                }
                            }

                            is RetroRoute.PlaylistDetail -> {
                                val playlist = playlists.find { it.id == route.playlistId }
                                if (playlist != null) {
                                    PlaylistDetailScreen(
                                        playlist = playlist,
                                        allTracks = allTracks,
                                        playback = playback,
                                        favoriteIds = favoriteIds,
                                        onBack = { vm.popBack() },
                                        onPlayTracks = vm::playTrackList,
                                        onShuffleTracks = vm::playAllShuffled,
                                        onToggleFavorite = vm::toggleFavorite,
                                        onPlayNext = vm::playNext,
                                        onAddToQueue = vm::addToQueue,
                                        onRename = { vm.renamePlaylist(playlist.id, it) },
                                        onDelete = { vm.deletePlaylist(playlist.id) },
                                        onAddTrack = { vm.addTrackToPlaylist(playlist.id, it) },
                                        onRemoveTrack = { vm.removeTrackFromPlaylist(playlist.id, it) },
                                        onReorder = { vm.reorderPlaylist(playlist.id, it) }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { vm.popBack() }
                                }
                            }

                            is RetroRoute.Visualizer -> VisualizerScreen(
                                playback = playback,
                                analysis = analysis,
                                mode = prefs.visualizerMode,
                                intensity = prefs.visualizerIntensity,
                                onBack = { if (!vm.popBack()) vm.navigate(RetroRoute.Home) },
                                onSelectMode = vm::setVisualizerMode,
                                onIntensityChange = vm::setVisualizerIntensity,
                                onTogglePlayPause = vm::togglePlayPause,
                                onPrev = vm::previousTrack,
                                onNext = vm::nextTrack
                            )

                            is RetroRoute.Equalizer -> EqualizerScreen(
                                eqState = eqState,
                                onBack = { vm.popBack() },
                                onToggleEnabled = vm::setEqEnabled,
                                onSelectPreset = vm::applyEqPreset,
                                onBandChange = vm::setEqBand,
                                onBassBoostChange = vm::setBassBoost,
                                onVirtualizerChange = vm::setVirtualizer,
                                onTrebleChange = vm::setTrebleBoost,
                                onBalanceChange = vm::setBalance
                            )

                            is RetroRoute.Settings -> SettingsScreen(
                                prefs = prefs,
                                isPlaying = playback.isPlaying,
                                onBack = { if (!vm.popBack()) vm.navigate(RetroRoute.Home) },
                                onThemeSelect = vm::setTheme,
                                onAccentSelect = { preset -> vm.setAccent(preset, true) },
                                onWheelSkinSelect = vm::setWheelSkin,
                                onPlayerSkinSelect = vm::setPlayerSkin,
                                onFontSelect = vm::setFontPreset,
                                onDynamicBgToggle = vm::setDynamicArtworkBg,
                                onHapticsToggle = vm::setHapticsEnabled,
                                onClickSoundToggle = vm::setClickSoundEnabled,
                                onBootAnimToggle = vm::setBootAnimationEnabled,
                                onReducedMotionToggle = vm::setReducedMotion,
                                onTiltToggle = vm::setDeviceTiltEnabled,
                                onUserNameChange = vm::setUserDisplayName,
                                onOpenEqualizer = { vm.navigate(RetroRoute.Equalizer) },
                                onRescanLibrary = {
                                    if (hasAudioPermission) vm.rescanLibrary()
                                    else audioPermissionLauncher.launch(audioPermissionName)
                                }
                            )
                        }
                    }

                    // Bottom Mini-Player + Navigation Bar
                    AnimatedVisibility(
                        visible = showChrome,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            playback.currentTrack?.let { current ->
                                if (currentRoute !is RetroRoute.Visualizer) {
                                    val dur = playback.durationMs.coerceAtLeast(1L)
                                    FloatingMiniPlayer(
                                        track = current,
                                        isPlaying = playback.isPlaying,
                                        progress = playback.positionMs.toFloat() / dur.toFloat(),
                                        isFavorite = current.id in favoriteIds,
                                        onOpenPlayer = { vm.navigate(RetroRoute.NowPlaying) },
                                        onTogglePlayPause = vm::togglePlayPause,
                                        onNext = vm::nextTrack,
                                        onToggleFavorite = { vm.toggleFavorite(current.id) }
                                    )
                                }
                            }

                            NavigationBar(
                                containerColor = palette.secondaryBackground.copy(alpha = 0.96f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                            ) {
                                navItems.forEach { item ->
                                    val selected = when (item.route) {
                                        is RetroRoute.Library -> currentRoute is RetroRoute.Library ||
                                            currentRoute is RetroRoute.AlbumDetail ||
                                            currentRoute is RetroRoute.ArtistDetail ||
                                            currentRoute is RetroRoute.PlaylistDetail
                                        else -> currentRoute == item.route
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { vm.navigate(item.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label, fontSize = 10.sp) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = palette.accent,
                                            selectedTextColor = palette.accent,
                                            indicatorColor = palette.accent.copy(alpha = 0.16f),
                                            unselectedIconColor = palette.textSecondary,
                                            unselectedTextColor = palette.textSecondary
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Short Pixel-Art Retro Boot Overlay
            BootAnimationOverlay(
                visible = showBoot,
                onFinished = vm::dismissBootOverlay
            )
        }
    }
}
