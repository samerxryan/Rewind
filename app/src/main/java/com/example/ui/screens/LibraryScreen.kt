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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.LibraryTab
import com.example.domain.model.Playlist
import com.example.domain.model.RetroRoute
import com.example.domain.model.SortOrder
import com.example.domain.model.Track
import com.example.playback.PlaybackUiState
import com.example.ui.components.ArtworkImage
import com.example.ui.components.CompactTrackRow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetroBeatPalette

@Composable
fun LibraryScreen(
    activeTab: LibraryTab,
    searchQuery: String,
    sortOrder: SortOrder,
    hasAudioPermission: Boolean,
    isScanning: Boolean = false,
    permissionDeniedOnce: Boolean = false,
    allTracks: List<Track>,
    albums: List<Album>,
    artists: List<Artist>,
    playlists: List<Playlist>,
    recentTracks: List<Track>,
    favoriteIds: Set<String>,
    playback: PlaybackUiState,
    onBack: () -> Unit,
    onSelectTab: (LibraryTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit = {},
    onRescan: () -> Unit = {},
    onImportFiles: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onShuffleTracks: (List<Track>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onAddTrackToPlaylist: (Long, String) -> Unit,
    onNavigate: (RetroRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = LocalRetroBeatPalette.current
    var sortMenuOpen by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var trackToAddPlaylist by remember { mutableStateOf<Track?>(null) }

    val q = searchQuery.trim().lowercase()
    val filteredSortedTracks = remember(allTracks, q, sortOrder) {
        val filtered = if (q.isEmpty()) allTracks else allTracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.genre.lowercase().contains(q)
        }
        when (sortOrder) {
            SortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            SortOrder.ALBUM -> filtered.sortedBy { it.album.lowercase() }
            SortOrder.DURATION -> filtered.sortedByDescending { it.durationMs }
            SortOrder.DATE_ADDED -> filtered.sortedByDescending { it.dateAddedSec }
        }
    }

    val filteredAlbums = remember(albums, q) {
        if (q.isEmpty()) albums else albums.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
    }
    val filteredArtists = remember(artists, q) {
        if (q.isEmpty()) artists else artists.filter { it.name.lowercase().contains(q) }
    }
    val favTracks = remember(filteredSortedTracks, favoriteIds) {
        filteredSortedTracks.filter { it.id in favoriteIds }
    }
    val addedTracks = remember(filteredSortedTracks) {
        filteredSortedTracks.sortedByDescending { it.dateAddedSec }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("library_screen")
    ) {
        // Header + actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "COLLECTION",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    color = palette.accent
                )
                Text(
                    text = "Music Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
            }
            Row {
                IconButton(
                    onClick = onRescan,
                    modifier = Modifier.testTag("library_rescan_button")
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Rescan device audio",
                        tint = if (isScanning) palette.accent else palette.textSecondary
                    )
                }
                IconButton(
                    onClick = onImportFiles,
                    modifier = Modifier.testTag("library_import_button")
                ) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = "Import audio files",
                        tint = palette.textSecondary
                    )
                }
                IconButton(
                    onClick = { showCreatePlaylistDialog = true },
                    modifier = Modifier.testTag("library_new_playlist_button")
                ) {
                    Icon(
                        Icons.Rounded.PlaylistAdd,
                        contentDescription = "New playlist",
                        tint = palette.accent
                    )
                }
                Box {
                    IconButton(
                        onClick = { sortMenuOpen = true },
                        modifier = Modifier.testTag("library_sort_button")
                    ) {
                        Icon(
                            Icons.Rounded.Sort,
                            contentDescription = "Sort tracks",
                            tint = palette.textSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                        containerColor = palette.surfaceElevated
                    ) {
                        SortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        order.label,
                                        color = if (order == sortOrder) palette.accent else palette.textPrimary,
                                        fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onSortChange(order)
                                    sortMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            placeholder = {
                Text("Search songs, artists, albums…", color = palette.textSecondary, fontSize = 14.sp)
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.textSecondary)
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.surface,
                unfocusedContainerColor = palette.surface,
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("library_search_input")
        )

        // Category Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibraryTab.entries) { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) palette.accent else palette.surface)
                        .border(
                            1.dp,
                            if (selected) palette.accent else palette.border,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 16.dp)
                        .testTag("library_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color(0xFF0A0810) else palette.textSecondary
                    )
                }
            }
        }

        // Scanning indicator or permission callout banner
        if (isScanning && activeTab == LibraryTab.SONGS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = palette.accent
                )
                Text(
                    text = "Scanning device storage for audio files…",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
            }
        } else if (!hasAudioPermission && activeTab == LibraryTab.SONGS) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Text(
                        text = if (permissionDeniedOnce) "Audio Permission Needed" else "Scan Local Audio Files",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (permissionDeniedOnce)
                            "Audio access was denied. Open App Settings to enable automatic scanning, or pick files manually with Import Files."
                        else
                            "Allow audio access to automatically scan MP3, FLAC, WAV, AAC, M4A, and OGG files on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = if (permissionDeniedOnce) onOpenAppSettings else onRequestPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.testTag("grant_audio_permission_button")
                        ) {
                            Text(
                                if (permissionDeniedOnce) "Open Settings" else "Allow Access",
                                color = Color(0xFF0A0810)
                            )
                        }
                        OutlinedButton(onClick = onImportFiles) {
                            Text("Import Files", color = palette.textPrimary)
                        }
                    }
                }
            }
        }

        // Content by tab
        when (activeTab) {
            LibraryTab.SONGS -> TrackListBody(
                tracks = filteredSortedTracks,
                playback = playback,
                favoriteIds = favoriteIds,
                emptyText = "No tracks match your filter.",
                onPlayTracks = onPlayTracks,
                onShuffle = { onShuffleTracks(filteredSortedTracks) },
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = { trackToAddPlaylist = it }
            )

            LibraryTab.FAVORITES -> TrackListBody(
                tracks = favTracks,
                playback = playback,
                favoriteIds = favoriteIds,
                emptyText = "No favorites yet. Tap the heart icon on any track to save it here.",
                onPlayTracks = onPlayTracks,
                onShuffle = { onShuffleTracks(favTracks) },
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = { trackToAddPlaylist = it }
            )

            LibraryTab.RECENT -> TrackListBody(
                tracks = if (q.isEmpty()) recentTracks else recentTracks.filter {
                    it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
                },
                playback = playback,
                favoriteIds = favoriteIds,
                emptyText = "Play a song to build your listening history.",
                onPlayTracks = onPlayTracks,
                onShuffle = { onShuffleTracks(recentTracks) },
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = { trackToAddPlaylist = it }
            )

            LibraryTab.ADDED -> TrackListBody(
                tracks = addedTracks,
                playback = playback,
                favoriteIds = favoriteIds,
                emptyText = "No recently added tracks.",
                onPlayTracks = onPlayTracks,
                onShuffle = { onShuffleTracks(addedTracks) },
                onToggleFavorite = onToggleFavorite,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = { trackToAddPlaylist = it }
            )

            LibraryTab.ALBUMS -> {
                if (filteredAlbums.isEmpty()) {
                    EmptyLibraryState("No albums found", Icons.Rounded.LibraryMusic)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(150.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredAlbums, key = { it.id }) { album ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(palette.surface)
                                    .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                                    .clickable { onNavigate(RetroRoute.AlbumDetail(album.id)) }
                                    .padding(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    ArtworkImage(
                                        artworkUri = album.artworkUri,
                                        fallbackRes = album.fallbackArtRes,
                                        contentDescription = album.title
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${album.artist} • ${album.trackCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            LibraryTab.ARTISTS -> {
                if (filteredArtists.isEmpty()) {
                    EmptyLibraryState("No artists found", Icons.Rounded.Person)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 160.dp)
                    ) {
                        items(filteredArtists, key = { it.name }) { artist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate(RetroRoute.ArtistDetail(artist.name)) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, palette.accent.copy(alpha = 0.55f), CircleShape)
                                ) {
                                    ArtworkImage(
                                        artworkUri = artist.artworkUri,
                                        fallbackRes = artist.fallbackArtRes,
                                        contentDescription = artist.name
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${artist.songCount} song${if (artist.songCount == 1) "" else "s"} • ${artist.albums.size} album${if (artist.albums.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.PLAYLISTS -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 160.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceElevated)
                                .border(1.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .clickable { showCreatePlaylistDialog = true }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Create New Playlist", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text("Organize tracks for any mood or session", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                    if (playlists.isEmpty()) {
                        item { EmptyLibraryState("No playlists yet", Icons.Rounded.PlaylistPlay) }
                    } else {
                        items(playlists, key = { it.id }) { playlist ->
                            val firstTrack = allTracks.firstOrNull { it.id in playlist.trackIds }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate(RetroRoute.PlaylistDetail(playlist.id)) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (firstTrack != null) {
                                        ArtworkImage(firstTrack.albumArtUri, firstTrack.fallbackArtRes, playlist.name)
                                    } else {
                                        Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = palette.accent)
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        "${playlist.trackIds.size} track${if (playlist.trackIds.size == 1) "" else "s"}",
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
    }

    // Create Playlist Dialog
    if (showCreatePlaylistDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = palette.surface,
            title = { Text("New Playlist", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        modifier = Modifier.testTag("create_playlist_name_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreatePlaylist(name, desc)
                            showCreatePlaylistDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Create", color = Color(0xFF0A0810)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Add Track to Playlist Dialog
    trackToAddPlaylist?.let { target ->
        AlertDialog(
            onDismissRequest = { trackToAddPlaylist = null },
            containerColor = palette.surface,
            title = { Text("Add to Playlist", color = palette.textPrimary) },
            text = {
                if (playlists.isEmpty()) {
                    Text("Create a playlist first.", color = palette.textSecondary)
                } else {
                    Column {
                        playlists.forEach { playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onAddTrackToPlaylist(playlist.id, target.id)
                                        trackToAddPlaylist = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = palette.accent)
                                Spacer(Modifier.width(10.dp))
                                Text(playlist.name, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    trackToAddPlaylist = null
                    showCreatePlaylistDialog = true
                }) { Text("New Playlist") }
            },
            dismissButton = {
                TextButton(onClick = { trackToAddPlaylist = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun TrackListBody(
    tracks: List<Track>,
    playback: PlaybackUiState,
    favoriteIds: Set<String>,
    emptyText: String,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onShuffle: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit
) {
    val palette = LocalRetroBeatPalette.current
    if (tracks.isEmpty()) {
        EmptyLibraryState(emptyText, Icons.Rounded.FavoriteBorder)
    } else {
        LazyColumn(contentPadding = PaddingValues(bottom = 160.dp)) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tracks.size} TRACK${if (tracks.size == 1) "" else "S"}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .clickable(onClick = onShuffle)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Text("Shuffle All", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    }
                }
            }
            itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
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
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    showArtwork = true
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(message: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val palette = LocalRetroBeatPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent.copy(alpha = 0.6f), modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}
