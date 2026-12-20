package com.example.data.repository

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.example.R
import com.example.data.audio.LocalMusicScanner
import com.example.data.db.FavoriteTrackEntity
import com.example.data.db.PlaybackHistoryEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackEntity
import com.example.data.db.RetroBeatDao
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.LyricLine
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class MusicRepository(
    private val context: Context,
    private val dao: RetroBeatDao
) {
    private val _scannedTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var mediaObserver: ContentObserver? = null

    fun startWatchingMediaStore(onChanged: () -> Unit) {
        if (mediaObserver != null) return
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                onChanged()
            }
        }
        val uris = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL))
            }
            add(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        }.distinct()
        runCatching {
            uris.forEach { uri ->
                context.contentResolver.registerContentObserver(uri, true, observer)
            }
            mediaObserver = observer
        }
    }

    fun stopWatchingMediaStore() {
        mediaObserver?.let { observer ->
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
        mediaObserver = null
    }

    val favoriteIds: Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

    val recentHistory: Flow<List<PlaybackHistoryEntity>> = dao.observeRecentHistory()

    val playlists: Flow<List<Playlist>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks()
    ) { entities, crossRefs ->
        val grouped = crossRefs.groupBy { it.playlistId }
        entities.map { entity ->
            val trackIds = grouped[entity.id]
                ?.sortedBy { it.position }
                ?.map { it.trackId }
                ?: emptyList()
            Playlist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                trackIds = trackIds,
                createdAt = entity.createdAt
            )
        }
    }

    val allTracks: Flow<List<Track>> = combine(
        _scannedTracks,
        dao.observeImportedTracks()
    ) { scanned, importedEntities ->
        val fallbackPool = listOf(
            R.drawable.img_album_neon_cyber,
            R.drawable.img_album_midnight_drive,
            R.drawable.img_album_pixel_arcade,
            R.drawable.img_album_obsidian_chrome
        )
        val imported = importedEntities.mapIndexed { idx, entity ->
            Track(
                id = entity.id,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                durationMs = entity.durationMs,
                dateAddedSec = entity.dateAddedSec,
                uriString = entity.uriString,
                fallbackArtRes = fallbackPool[idx % fallbackPool.size],
                format = entity.format,
                genre = "Imported"
            )
        }
        (scanned + imported).distinctBy { it.id }
    }

    val albums: Flow<List<Album>> = allTracks.map { tracks ->
        tracks.groupBy { "${it.album}__${it.albumArtist}" }
            .map { (key, list) ->
                val sorted = list.sortedBy { it.trackNumber }
                val first = sorted.first()
                Album(
                    id = key,
                    title = first.album,
                    artist = first.albumArtist,
                    tracks = sorted,
                    artworkUri = first.albumArtUri,
                    fallbackArtRes = first.fallbackArtRes
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    val artists: Flow<List<Artist>> = allTracks.map { tracks ->
        tracks.groupBy { it.artist }
            .map { (artistName, artistTracks) ->
                val artistAlbums = artistTracks.groupBy { it.album }.map { (_, albumTracks) ->
                    val first = albumTracks.first()
                    Album(
                        id = "${first.album}__$artistName",
                        title = first.album,
                        artist = artistName,
                        tracks = albumTracks.sortedBy { it.trackNumber },
                        artworkUri = first.albumArtUri,
                        fallbackArtRes = first.fallbackArtRes
                    )
                }
                Artist(
                    name = artistName,
                    tracks = artistTracks.sortedBy { it.title.lowercase() },
                    albums = artistAlbums
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    suspend fun purgeLegacyDemoArtifacts() {
        runCatching {
            val legacyDir = java.io.File(context.filesDir, "retrobeat_synth_studio")
            if (legacyDir.exists()) legacyDir.deleteRecursively()
        }
        runCatching {
            dao.deleteLegacyDemoFavorites()
            dao.deleteLegacyDemoHistory()
            dao.deleteLegacyDemoPlaylistTracks()
            dao.deleteLegacyDemoPlaylist()
        }
    }

    suspend fun scanLocalLibrary() {
        _isScanning.value = true
        try {
            _scannedTracks.value = LocalMusicScanner.scanDeviceAudio(context)
        } finally {
            _isScanning.value = false
        }
    }

    suspend fun importAudioUri(uri: Uri): Boolean {
        val entity = LocalMusicScanner.extractImportedTrack(context, uri) ?: return false
        dao.insertImportedTrack(entity)
        return true
    }

    suspend fun toggleFavorite(trackId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(trackId)
        } else {
            dao.addFavorite(FavoriteTrackEntity(trackId))
        }
    }

    suspend fun recordPlayback(trackId: String, positionMs: Long = 0L) {
        val existing = dao.getHistory(trackId)
        dao.upsertHistory(
            PlaybackHistoryEntity(
                trackId = trackId,
                lastPlayedAt = System.currentTimeMillis(),
                playCount = (existing?.playCount ?: 0) + 1,
                lastPositionMs = positionMs
            )
        )
    }

    suspend fun updateTrackPosition(trackId: String, positionMs: Long) {
        val existing = dao.getHistory(trackId)
        if (existing != null) {
            dao.upsertHistory(existing.copy(lastPositionMs = positionMs))
        }
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        dao.renamePlaylist(playlistId, newName.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: String) {
        val existing = dao.getTracksForPlaylist(playlistId)
        if (existing.any { it.trackId == trackId }) return
        val nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
        dao.insertPlaylistTrack(PlaylistTrackEntity(playlistId, trackId, nextPos))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun reorderPlaylist(playlistId: Long, orderedTrackIds: List<String>) {
        dao.clearPlaylistTracks(playlistId)
        val entries = orderedTrackIds.mapIndexed { idx, trackId ->
            PlaylistTrackEntity(playlistId, trackId, idx)
        }
        dao.insertPlaylistTracks(entries)
    }

    suspend fun loadLyrics(track: Track): List<LyricLine> {
        return LocalMusicScanner.loadLyricsForTrack(context, track)
    }
}
