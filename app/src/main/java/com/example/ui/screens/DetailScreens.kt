package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.Playlist
import com.example.domain.model.RetroRoute
import com.example.domain.model.Track
import com.example.playback.PlaybackUiState
import com.example.ui.components.ArtworkImage
import com.example.ui.components.CompactTrackRow
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetroBeatPalette

@Composable
fun AlbumDetailScreen(
    album: Album,
    playback: PlaybackUiState,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onShuffleTracks: (List<Track>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val palette = LocalRetroBeatPalette.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 160.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(
                    text = "${album.artist.uppercase()} • ${album.title.uppercase()}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Sleek centered album artwork inspired by reference Image 2
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.5.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                ) {
                    ArtworkImage(album.artworkUri, album.fallbackArtRes, album.title)
                }
                Spacer(Modifier.height(14.dp))
                Text(album.title, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                Text(
                    "${album.artist} • ${album.trackCount} tracks • ${formatTimeMs(album.totalDurationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { onPlayTracks(album.tracks, 0, true) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF0A0810))
                        Spacer(Modifier.width(6.dp))
                        Text("Play Album", color = Color(0xFF0A0810))
                    }
                    OutlinedButton(
                        onClick = { onShuffleTracks(album.tracks) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = palette.accent)
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle", color = palette.textPrimary)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        itemsIndexed(album.tracks, key = { _, t -> t.id }) { idx, track ->
            CompactTrackRow(
                track = track,
                index = idx,
                isCurrent = playback.currentTrack?.id == track.id,
                isPlaying = playback.isPlaying,
                isFavorite = track.id in favoriteIds,
                onClick = { onPlayTracks(album.tracks, idx, false) },
                onToggleFavorite = { onToggleFavorite(track.id) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
                showArtwork = false
            )
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artist: Artist,
    playback: PlaybackUiState,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onNavigate: (RetroRoute) -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onShuffleTracks: (List<Track>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val palette = LocalRetroBeatPalette.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 160.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text("ARTIST PROFILE", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, letterSpacing = 1.4.sp, color = palette.accent)
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .border(2.dp, palette.accent.copy(alpha = 0.65f), CircleShape)
                ) {
                    ArtworkImage(artist.artworkUri, artist.fallbackArtRes, artist.name)
                }
                Spacer(Modifier.height(12.dp))
                Text(artist.name, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                Text(
                    "${artist.songCount} songs • ${artist.albums.size} albums",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { onPlayTracks(artist.tracks, 0, true) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF0A0810))
                        Spacer(Modifier.width(6.dp))
                        Text("Play All", color = Color(0xFF0A0810))
                    }
                    OutlinedButton(
                        onClick = { onShuffleTracks(artist.tracks) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = palette.accent)
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle", color = palette.textPrimary)
                    }
                }
            }
        }

        if (artist.albums.isNotEmpty()) {
            item {
                Text(
                    text = "Albums",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 10.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(artist.albums, key = { it.id }) { album ->
                        Column(
                            modifier = Modifier
                                .width(128.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                                .clickable { onNavigate(RetroRoute.AlbumDetail(album.id)) }
                                .padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(112.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            ) {
                                ArtworkImage(album.artworkUri, album.fallbackArtRes, album.title)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(album.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Tracks",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 6.dp)
            )
        }
        itemsIndexed(artist.tracks, key = { _, t -> t.id }) { idx, track ->
            CompactTrackRow(
                track = track,
                index = idx,
                isCurrent = playback.currentTrack?.id == track.id,
                isPlaying = playback.isPlaying,
                isFavorite = track.id in favoriteIds,
                onClick = { onPlayTracks(artist.tracks, idx, false) },
                onToggleFavorite = { onToggleFavorite(track.id) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
                showArtwork = true
            )
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    allTracks: List<Track>,
    playback: PlaybackUiState,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onShuffleTracks: (List<Track>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onAddTrack: (String) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val palette = LocalRetroBeatPalette.current
    val tracks = remember(playlist.trackIds, allTracks) {
        val byId = allTracks.associateBy { it.id }
        playlist.trackIds.mapNotNull { byId[it] }
    }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 160.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Row {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add songs", tint = palette.accent)
                    }
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist", tint = palette.textSecondary)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = Color(0xFFF87171))
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.surfaceElevated)
                        .border(1.5.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val cover = tracks.firstOrNull()
                    if (cover != null) {
                        ArtworkImage(cover.albumArtUri, cover.fallbackArtRes, playlist.name)
                    } else {
                        Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = palette.accent, modifier = Modifier.size(48.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(playlist.name, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                Text(
                    "${tracks.size} track${if (tracks.size == 1) "" else "s"}" +
                        if (playlist.description.isNotBlank()) " • ${playlist.description}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, true) },
                        enabled = tracks.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF0A0810))
                        Spacer(Modifier.width(6.dp))
                        Text("Play", color = Color(0xFF0A0810))
                    }
                    OutlinedButton(
                        onClick = { if (tracks.isNotEmpty()) onShuffleTracks(tracks) },
                        enabled = tracks.isNotEmpty(),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = palette.accent)
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle", color = palette.textPrimary)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        if (tracks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("This playlist is empty.", color = palette.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { showAddDialog = true }) {
                        Text("Add Tracks", color = palette.accent)
                    }
                }
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        CompactTrackRow(
                            track = track,
                            index = idx,
                            isCurrent = playback.currentTrack?.id == track.id,
                            isPlaying = playback.isPlaying,
                            isFavorite = track.id in favoriteIds,
                            onClick = { onPlayTracks(tracks, idx, false) },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onRemoveFromPlaylist = { onRemoveTrack(track.id) },
                            showArtwork = false
                        )
                    }
                    Column {
                        if (idx > 0) {
                            IconButton(onClick = {
                                val reordered = playlist.trackIds.toMutableList()
                                val item = reordered.removeAt(idx)
                                reordered.add(idx - 1, item)
                                onReorder(reordered)
                            }) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (idx < tracks.lastIndex) {
                            IconButton(onClick = {
                                val reordered = playlist.trackIds.toMutableList()
                                val item = reordered.removeAt(idx)
                                reordered.add(idx + 1, item)
                                onReorder(reordered)
                            }) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(playlist.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = palette.surface,
            title = { Text("Rename Playlist", color = palette.textPrimary) },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true)
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) onRename(newName)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Save", color = Color(0xFF0A0810)) }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.surface,
            title = { Text("Delete \"${playlist.name}\"?", color = palette.textPrimary) },
            text = { Text("Your audio files remain untouched on the device.", color = palette.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showAddDialog) {
        val candidates = allTracks.filter { it.id !in playlist.trackIds }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = palette.surface,
            title = { Text("Add Songs", color = palette.textPrimary) },
            text = {
                if (candidates.isEmpty()) {
                    Text("All library tracks are already in this playlist.", color = palette.textSecondary)
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        items(candidates, key = { it.id }) { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onAddTrack(t.id) }
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(t.title, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(t.artist, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddDialog = false }) { Text("Done") } }
        )
    }
}
