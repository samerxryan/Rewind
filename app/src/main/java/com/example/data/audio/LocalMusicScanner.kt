package com.example.data.audio

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import com.example.R
import com.example.data.db.ImportedTrackEntity
import com.example.domain.model.LyricLine
import com.example.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object LocalMusicScanner {

    private val fallbackArtPool = listOf(
        R.drawable.img_album_neon_cyber,
        R.drawable.img_album_midnight_drive,
        R.drawable.img_album_pixel_arcade,
        R.drawable.img_album_obsidian_chrome
    )

    private val supportedExtensions = setOf(
        "mp3", "flac", "wav", "aac", "m4a", "ogg", "opus", "wma", "amr", "3gp", "webm"
    )

    suspend fun scanDeviceAudio(context: Context): List<Track> = withContext(Dispatchers.IO) {
        val tracksById = linkedMapOf<String, Track>()
        val collections = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL))
            }
            add(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        }.distinct()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_ALARM,
            MediaStore.Audio.Media.IS_NOTIFICATION
        )

        // Broad query: do NOT require IS_MUSIC != 0 or DURATION >= 3000 at SQL level because
        // downloaded MP3/WAV/M4A files often have NULL/0 IS_MUSIC or DURATION in MediaStore.
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        for (collection in collections) {
            try {
                context.contentResolver.query(
                    collection,
                    projection,
                    null,
                    null,
                    sortOrder
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                    if (idCol == -1) return@use
                    val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                    val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                    val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                    val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                    val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                    val isMusicCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
                    val isRingtoneCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE)
                    val isAlarmCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_ALARM)
                    val isNotifCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val trackKey = "local_$id"
                        if (trackKey in tracksById) continue

                        val isRingtone = isRingtoneCol != -1 && cursor.getInt(isRingtoneCol) != 0
                        val isAlarm = isAlarmCol != -1 && cursor.getInt(isAlarmCol) != 0
                        val isNotif = isNotifCol != -1 && cursor.getInt(isNotifCol) != 0
                        if (isRingtone || isAlarm || isNotif) continue

                        val filePath = if (dataCol != -1) cursor.getString(dataCol) else null
                        val lowerPath = filePath?.lowercase().orEmpty()
                        if (lowerPath.contains("/ringtones/") ||
                            lowerPath.contains("/alarms/") ||
                            lowerPath.contains("/notifications/") ||
                            lowerPath.contains("/ui/")
                        ) continue

                        val displayName = (if (nameCol != -1) cursor.getString(nameCol) else null)
                            ?: filePath?.substringAfterLast('/')
                            ?: ""
                        val mimeType = if (mimeCol != -1) cursor.getString(mimeCol)?.lowercase().orEmpty() else ""
                        val ext = displayName.substringAfterLast('.', "").lowercase()
                        val isMusic = isMusicCol != -1 && cursor.getInt(isMusicCol) != 0

                        val hasSupportedFormat = ext in supportedExtensions || mimeType.startsWith("audio/")
                        if (!isMusic && !hasSupportedFormat) continue

                        val contentUri = ContentUris.withAppendedId(collection, id)
                        var durationMs = if (durationCol != -1) cursor.getLong(durationCol).coerceAtLeast(0L) else 0L
                        var rawTitle = if (titleCol != -1) cursor.getString(titleCol) else null
                        var rawArtist = if (artistCol != -1) cursor.getString(artistCol) else null
                        var rawAlbum = if (albumCol != -1) cursor.getString(albumCol) else null

                        // Ignore ultra-short notification blips if MediaStore reported a real duration < 1.5s
                        if (durationMs in 1L..1499L && !isMusic) continue

                        // If MediaStore left duration empty on a real audio file, try quick fallback metadata lookup
                        if (durationMs == 0L && hasSupportedFormat) {
                            runCatching {
                                val mmr = MediaMetadataRetriever()
                                try {
                                    mmr.setDataSource(context, contentUri)
                                    durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                                        ?.toLongOrNull() ?: 0L
                                    if (rawTitle.isNullOrBlank()) {
                                        rawTitle = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                                    }
                                    if (rawArtist.isNullOrBlank()) {
                                        rawArtist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                                    }
                                    if (rawAlbum.isNullOrBlank()) {
                                        rawAlbum = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                                    }
                                } finally {
                                    runCatching { mmr.release() }
                                }
                            }
                        }

                        val title = rawTitle?.takeIf { it.isNotBlank() }
                            ?: displayName.substringBeforeLast('.').ifBlank { "Audio Track $id" }
                        val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                        val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Singles" else rawAlbum
                        val albumId = if (albumIdCol != -1) cursor.getLong(albumIdCol) else 0L
                        val rawTrackNum = if (trackCol != -1) cursor.getInt(trackCol) else 1
                        val trackNum = if (rawTrackNum > 1000) rawTrackNum % 1000 else rawTrackNum.coerceAtLeast(1)
                        val dateAdded = if (dateCol != -1) cursor.getLong(dateCol) else 0L

                        val artworkUri = if (albumId > 0L) {
                            ContentUris.withAppendedId(
                                Uri.parse("content://media/external/audio/albumart"),
                                albumId
                            ).toString()
                        } else null

                        val fallback = fallbackArtPool[kotlin.math.abs(album.hashCode()) % fallbackArtPool.size]
                        tracksById[trackKey] = Track(
                            id = trackKey,
                            title = title,
                            artist = artist,
                            album = album,
                            albumArtist = artist,
                            genre = "Local Audio",
                            durationMs = durationMs,
                            trackNumber = trackNum,
                            dateAddedSec = dateAdded,
                            uriString = contentUri.toString(),
                            albumArtUri = artworkUri,
                            fallbackArtRes = fallback,
                            format = ext.uppercase().ifEmpty {
                                mimeType.substringAfter('/').uppercase().ifEmpty { "AUDIO" }
                            },
                            bitrateKbps = 0,
                            filePath = filePath
                        )
                    }
                }
            } catch (_: SecurityException) {
                // Permission denied or revoked while querying
            } catch (_: Exception) {
                // Continue trying fallback collection
            }
        }
        tracksById.values.toList()
    }

    suspend fun extractImportedTrack(context: Context, uri: Uri): ImportedTrackEntity? =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val displayName = queryDisplayName(context, uri) ?: "Imported Track"
                val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() } ?: displayName.substringBeforeLast('.')
                val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
                val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() } ?: "Imported"
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                val ext = displayName.substringAfterLast('.', "AUDIO").uppercase()

                ImportedTrackEntity(
                    id = "saf_${uri.toString().hashCode().toUInt()}",
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = durationMs,
                    uriString = uri.toString(),
                    format = ext,
                    dateAddedSec = System.currentTimeMillis() / 1000L
                )
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    suspend fun loadLyricsForTrack(context: Context, track: Track): List<LyricLine> =
        withContext(Dispatchers.IO) {
            track.lyricsRaw?.takeIf { it.isNotBlank() }?.let { return@withContext parseLyrics(it) }

            // Check matching sidecar .lrc file when local file path is known
            track.filePath?.let { path ->
                val lrcFile = File(path.substringBeforeLast('.') + ".lrc")
                if (lrcFile.exists() && lrcFile.canRead()) {
                    val content = runCatching { lrcFile.readText() }.getOrNull()
                    if (!content.isNullOrBlank()) return@withContext parseLyrics(content)
                }
            }
            emptyList()
        }

    fun parseLyrics(raw: String): List<LyricLine> {
        val timestampRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
        val lines = mutableListOf<LyricLine>()
        raw.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val match = timestampRegex.find(trimmed)
            if (match != null) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues.getOrNull(3).orEmpty()
                val fracMs = when (fracRaw.length) {
                    1 -> fracRaw.toLong() * 100L
                    2 -> fracRaw.toLong() * 10L
                    3 -> fracRaw.toLong()
                    else -> 0L
                }
                val ts = (min * 60_000L) + (sec * 1_000L) + fracMs
                val text = trimmed.replace(timestampRegex, "").trim()
                if (text.isNotEmpty()) lines.add(LyricLine(ts, text))
            } else if (!trimmed.startsWith("[")) {
                lines.add(LyricLine(null, trimmed))
            }
        }
        return lines.sortedWith(compareBy<LyricLine> { it.timestampMs ?: Long.MAX_VALUE })
    }

    suspend fun extractAccentColor(context: Context, track: Track?): Color? =
        withContext(Dispatchers.IO) {
            if (track == null) return@withContext null
            val bitmap: Bitmap? = runCatching {
                val artUri = track.albumArtUri?.let(Uri::parse)
                if (artUri != null) {
                    context.contentResolver.openInputStream(artUri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                } else {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeResource(context.resources, track.fallbackArtRes, opts)
                }
            }.getOrNull() ?: return@withContext null

            val nonNullBitmap = bitmap ?: return@withContext null
            val palette = Palette.from(nonNullBitmap).generate()
            val colorInt = palette.getVibrantColor(
                palette.getLightVibrantColor(
                    palette.getMutedColor(0xFFA855F7.toInt())
                )
            )
            Color(colorInt)
        }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
        }.getOrNull()
    }
}
