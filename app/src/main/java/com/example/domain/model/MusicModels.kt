package com.example.domain.model

import androidx.annotation.DrawableRes

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String = artist,
    val genre: String = "Electronic",
    val durationMs: Long,
    val trackNumber: Int = 1,
    val dateAddedSec: Long = 0L,
    val uriString: String,
    val albumArtUri: String? = null,
    @DrawableRes val fallbackArtRes: Int,
    val format: String = "MP3",
    val bitrateKbps: Int = 320,
    val lyricsRaw: String? = null,
    val filePath: String? = null
)

data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val tracks: List<Track>,
    val artworkUri: String? = tracks.firstOrNull()?.albumArtUri,
    @DrawableRes val fallbackArtRes: Int = tracks.first().fallbackArtRes
) {
    val trackCount: Int get() = tracks.size
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }
}

data class Artist(
    val name: String,
    val tracks: List<Track>,
    val albums: List<Album>,
    val artworkUri: String? = tracks.firstOrNull()?.albumArtUri,
    @DrawableRes val fallbackArtRes: Int = tracks.first().fallbackArtRes
) {
    val songCount: Int get() = tracks.size
}

data class Playlist(
    val id: Long,
    val name: String,
    val description: String = "",
    val trackIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class LyricLine(
    val timestampMs: Long?,
    val text: String
)

enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites"),
    RECENT("Recent"),
    ADDED("Added")
}

enum class SortOrder(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION("Duration"),
    DATE_ADDED("Date Added")
}

enum class RepeatModeState(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One")
}

enum class VisualizerMode(val label: String) {
    PIXEL_SPECTRUM("Pixel Matrix"),
    RETRO_BARS("Spectrum Bars"),
    NEON_WAVE("Neon Wave"),
    CYBER_ORBS("Orbital Pulse")
}

enum class EqualizerPreset(
    val label: String,
    val bandRatios: List<Float>,
    val bassBoost: Float,
    val virtualizer: Float
) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f), 0f, 0f),
    ROCK("Rock", listOf(0.55f, 0.35f, -0.15f, 0.35f, 0.6f), 0.4f, 0.25f),
    POP("Pop", listOf(-0.1f, 0.25f, 0.5f, 0.35f, -0.05f), 0.2f, 0.3f),
    JAZZ("Jazz", listOf(0.35f, 0.2f, -0.1f, 0.25f, 0.4f), 0.25f, 0.45f),
    CLASSICAL("Classical", listOf(0.4f, 0.2f, -0.1f, 0.3f, 0.45f), 0.1f, 0.5f),
    ELECTRONIC("Electronic", listOf(0.65f, 0.3f, 0.0f, 0.45f, 0.7f), 0.7f, 0.55f),
    HIP_HOP("Hip-Hop", listOf(0.75f, 0.4f, 0.0f, 0.15f, 0.3f), 0.8f, 0.35f),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f), 0f, 0f)
}

sealed interface RetroRoute {
    data object Home : RetroRoute
    data object NowPlaying : RetroRoute
    data class Library(val initialTab: LibraryTab = LibraryTab.SONGS) : RetroRoute
    data class AlbumDetail(val albumId: String) : RetroRoute
    data class ArtistDetail(val artistName: String) : RetroRoute
    data class PlaylistDetail(val playlistId: Long) : RetroRoute
    data object Visualizer : RetroRoute
    data object Equalizer : RetroRoute
    data object Settings : RetroRoute
}

data class AudioAnalysisFrame(
    val bars: List<Float> = List(24) { 0.06f },
    val waveform: List<Float> = List(48) { 0f },
    val bassEnergy: Float = 0f,
    val rmsEnergy: Float = 0f
)

data class EqualizerState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val preset: EqualizerPreset = EqualizerPreset.ELECTRONIC,
    val bandFrequenciesHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val bassBoostSupported: Boolean = false,
    val bassBoostStrength: Int = 350, // 0..1000
    val trebleBoost: Float = 0f,      // -1..1
    val balance: Float = 0f,          // -1 (L)..1 (R)
    val virtualizerSupported: Boolean = false,
    val virtualizerStrength: Int = 250,
    val supportMessage: String = "Play a track to initialize hardware audio effects."
)
