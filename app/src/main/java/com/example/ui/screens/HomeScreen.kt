package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.Album
import com.example.domain.model.AudioAnalysisFrame
import com.example.domain.model.LibraryTab
import com.example.domain.model.Playlist
import com.example.domain.model.RetroRoute
import com.example.domain.model.Track
import com.example.domain.model.VisualizerMode
import com.example.playback.PlaybackUiState
import com.example.ui.components.ArtworkImage
import com.example.ui.components.CompactTrackRow
import com.example.ui.components.VisualizerCanvas
import com.example.ui.components.formatTimeMs
import com.example.ui.state.LibraryStats
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetroBeatPalette
import java.util.Calendar

@Composable
fun HomeScreen(
    userName: String,
    stats: LibraryStats,
    playback: PlaybackUiState,
    analysis: AudioAnalysisFrame,
    allTracks: List<Track>,
    recentTracks: List<Track>,
    albums: List<Album>,
    playlists: List<Playlist>,
    favoriteIds: Set<String>,
    isScanning: Boolean,
    onNavigate: (RetroRoute) -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroBeatPalette.current
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "GOOD MORNING"
            hour < 18 -> "GOOD AFTERNOON"
            else -> "LATE NIGHT DECK"
        }
    }

    val favoriteTracks = remember(allTracks, favoriteIds) {
        allTracks.filter { it.id in favoriteIds }
    }
    val recentlyAdded = remember(allTracks) {
        allTracks.sortedByDescending { it.dateAddedSec }.take(5)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 160.dp)
    ) {
        // Header Greeting
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_logo_rewind),
                        contentDescription = "Rewind logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_brand_logo")
                    )
                    Column {
                        Text(
                            text = "$greeting // ${userName.uppercase()}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            letterSpacing = 1.4.sp,
                            color = palette.accent
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "REWIND",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onRescan,
                        modifier = Modifier.testTag("home_rescan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Rescan library",
                            tint = if (isScanning) palette.accent else palette.textSecondary
                        )
                    }
                    IconButton(
                        onClick = { onNavigate(RetroRoute.Settings) },
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Customize theme",
                            tint = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Signature Hero Current Deck Card or Empty Scan Card
        if (playback.currentTrack == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.surfaceElevated,
                                    palette.surface,
                                    palette.chassisBottom
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = palette.accent.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(26.dp)
                        )
                        .clickable(onClick = onRescan)
                        .padding(20.dp)
                        .testTag("home_empty_scan_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isScanning) "SCANNING DEVICE…" else "NO LOCAL AUDIO FOUND",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                                color = palette.accent
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap to scan your phone's music",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Or import audio files from the Library tab.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
        playback.currentTrack?.let { current ->
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.surfaceElevated,
                                    palette.surface,
                                    palette.chassisBottom
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    palette.accent.copy(alpha = 0.65f),
                                    palette.border,
                                    palette.secondaryAccent.copy(alpha = 0.25f)
                                )
                            ),
                            shape = RoundedCornerShape(26.dp)
                        )
                        .clickable { onNavigate(RetroRoute.NowPlaying) }
                        .padding(16.dp)
                        .testTag("home_hero_card")
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            ) {
                                ArtworkImage(
                                    artworkUri = current.albumArtUri,
                                    fallbackRes = current.fallbackArtRes,
                                    contentDescription = current.title
                                )
                            }

                            Spacer(Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (playback.isPlaying) palette.accent else palette.textSecondary)
                                    )
                                    Text(
                                        text = if (playback.isPlaying) "NOW PLAYING" else "READY ON DECK",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.2.sp,
                                        color = if (playback.isPlaying) palette.accent else palette.textSecondary
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = current.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${current.artist} • ${current.album}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${formatTimeMs(playback.positionMs)} / ${formatTimeMs(playback.durationMs)}  •  ${current.format}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = palette.textSecondary
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Surface(
                                onClick = onTogglePlayPause,
                                shape = CircleShape,
                                color = palette.accent,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_hero_play_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                        tint = Color(0xFF0A0810),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Subtle live PCM strip inside hero deck
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.screenBg.copy(alpha = 0.72f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            VisualizerCanvas(
                                analysis = analysis,
                                mode = VisualizerMode.PIXEL_SPECTRUM,
                                intensity = 0.9f,
                                isPlaying = playback.isPlaying
                            )
                        }
                    }
                }
            }
        }

        // Quick Tools Row
        item {
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    QuickDeckChip("Click Deck", Icons.Rounded.PlayArrow, palette.accent) {
                        onNavigate(RetroRoute.NowPlaying)
                    }
                }
                item {
                    QuickDeckChip("Visualizer", Icons.Rounded.GraphicEq, palette.highlight) {
                        onNavigate(RetroRoute.Visualizer)
                    }
                }
                item {
                    QuickDeckChip("Equalizer", Icons.Rounded.Equalizer, palette.secondaryAccent) {
                        onNavigate(RetroRoute.Equalizer)
                    }
                }
                item {
                    QuickDeckChip("Favorites", Icons.Rounded.Favorite, Color(0xFFEC4899)) {
                        onNavigate(RetroRoute.Library(LibraryTab.FAVORITES))
                    }
                }
                item {
                    QuickDeckChip("Playlists", Icons.Rounded.PlaylistPlay, Color(0xFF38BDF8)) {
                        onNavigate(RetroRoute.Library(LibraryTab.PLAYLISTS))
                    }
                }
            }
        }

        // Music Library Stats Grid
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("TRACKS", "${stats.totalTracks}", Icons.Rounded.LibraryMusic, Modifier.weight(1f)) {
                    onNavigate(RetroRoute.Library(LibraryTab.SONGS))
                }
                StatTile("ALBUMS", "${stats.totalAlbums}", Icons.Rounded.Album, Modifier.weight(1f)) {
                    onNavigate(RetroRoute.Library(LibraryTab.ALBUMS))
                }
                StatTile("FAVS", "${stats.totalFavorites}", Icons.Rounded.Favorite, Modifier.weight(1f)) {
                    onNavigate(RetroRoute.Library(LibraryTab.FAVORITES))
                }
                StatTile("LISTS", "${stats.totalPlaylists}", Icons.Rounded.QueueMusic, Modifier.weight(1f)) {
                    onNavigate(RetroRoute.Library(LibraryTab.PLAYLISTS))
                }
            }
        }

        // Recently Played Section
        if (recentTracks.isNotEmpty()) {
            item {
                SectionHeader("Recently Played", "See all") {
                    onNavigate(RetroRoute.Library(LibraryTab.RECENT))
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(recentTracks.take(8)) { idx, track ->
                        AlbumOrTrackCard(
                            title = track.title,
                            subtitle = track.artist,
                            artworkUri = track.albumArtUri,
                            fallbackRes = track.fallbackArtRes,
                            isActive = playback.currentTrack?.id == track.id,
                            onClick = { onPlayTracks(recentTracks, idx, true) }
                        )
                    }
                }
            }
        }

        // Albums Shelf
        if (albums.isNotEmpty()) {
            item {
                SectionHeader("Albums", "Browse") {
                    onNavigate(RetroRoute.Library(LibraryTab.ALBUMS))
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albums, key = { it.id }) { album ->
                        AlbumOrTrackCard(
                            title = album.title,
                            subtitle = "${album.artist} • ${album.trackCount} track${if (album.trackCount == 1) "" else "s"}",
                            artworkUri = album.artworkUri,
                            fallbackRes = album.fallbackArtRes,
                            isActive = playback.currentTrack?.album == album.title,
                            onClick = { onNavigate(RetroRoute.AlbumDetail(album.id)) }
                        )
                    }
                }
            }
        }

        // Featured Playlists
        if (playlists.isNotEmpty()) {
            item {
                SectionHeader("Featured Playlists", "Manage") {
                    onNavigate(RetroRoute.Library(LibraryTab.PLAYLISTS))
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        val coverTrack = allTracks.firstOrNull { it.id in playlist.trackIds }
                        Box(
                            modifier = Modifier
                                .width(204.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                                .clickable { onNavigate(RetroRoute.PlaylistDetail(playlist.id)) }
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (coverTrack != null) {
                                        ArtworkImage(
                                            artworkUri = coverTrack.albumArtUri,
                                            fallbackRes = coverTrack.fallbackArtRes,
                                            contentDescription = playlist.name
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.PlaylistPlay,
                                            contentDescription = null,
                                            tint = palette.accent
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${playlist.trackIds.size} tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Favorites quick shelf
        if (favoriteTracks.isNotEmpty()) {
            item {
                SectionHeader("Favorite Tracks", "Open") {
                    onNavigate(RetroRoute.Library(LibraryTab.FAVORITES))
                }
            }
            itemsIndexed(favoriteTracks.take(3)) { idx, track ->
                CompactTrackRow(
                    track = track,
                    index = idx,
                    isCurrent = playback.currentTrack?.id == track.id,
                    isPlaying = playback.isPlaying,
                    isFavorite = true,
                    onClick = { onPlayTracks(favoriteTracks, idx, true) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    showArtwork = true
                )
            }
        }

        // Recently Added Tracks
        if (recentlyAdded.isNotEmpty()) {
            item {
                SectionHeader("Recently Added", "All songs") {
                    onNavigate(RetroRoute.Library(LibraryTab.ADDED))
                }
            }
            itemsIndexed(recentlyAdded) { idx, track ->
                CompactTrackRow(
                    track = track,
                    index = idx,
                    isCurrent = playback.currentTrack?.id == track.id,
                    isPlaying = playback.isPlaying,
                    isFavorite = track.id in favoriteIds,
                    onClick = { onPlayTracks(recentlyAdded, idx, false) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    showArtwork = true
                )
            }
        }
    }
}

@Composable
private fun QuickDeckChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val palette = LocalRetroBeatPalette.current
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalRetroBeatPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            letterSpacing = 0.8.sp,
            color = palette.textSecondary
        )
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String, onAction: () -> Unit) {
    val palette = LocalRetroBeatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 22.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent
            )
        }
    }
}

@Composable
private fun AlbumOrTrackCard(
    title: String,
    subtitle: String,
    artworkUri: String?,
    fallbackRes: Int,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalRetroBeatPalette.current
    Column(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface)
            .border(
                width = 1.dp,
                color = if (isActive) palette.accent.copy(alpha = 0.7f) else palette.border,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(12.dp))
        ) {
            ArtworkImage(
                artworkUri = artworkUri,
                fallbackRes = fallbackRes,
                contentDescription = title
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isActive) palette.accent else palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
