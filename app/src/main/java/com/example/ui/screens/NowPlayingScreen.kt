package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AudioAnalysisFrame
import com.example.domain.model.RepeatModeState
import com.example.domain.model.VisualizerMode
import com.example.playback.PlaybackUiState
import com.example.ui.components.ClickWheel
import com.example.ui.components.VisualizerCanvas
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetroBeatPalette
import com.example.ui.theme.PlayerSkin
import com.example.ui.theme.WheelSkin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    analysis: AudioAnalysisFrame,
    isFavorite: Boolean,
    wheelSkin: WheelSkin,
    playerSkin: PlayerSkin,
    visualizerMode: VisualizerMode,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    tiltEnabled: Boolean,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onWheelScroll: (Int) -> Unit,
    onJumpQueue: (Int) -> Unit,
    onRemoveQueue: (Int) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onSelectVisualizerMode: (VisualizerMode) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = LocalRetroBeatPalette.current
    val track = playback.currentTrack

    var showQueueSheet by remember { mutableStateOf(false) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    val cycleVisualizerMode = {
        val entries = VisualizerMode.entries
        val next = entries[(entries.indexOf(visualizerMode) + 1) % entries.size]
        onSelectVisualizerMode(next)
    }

    val chassisColors = remember(playerSkin, palette) {
        when (playerSkin) {
            PlayerSkin.RETRO_CHASSIS -> listOf(palette.chassisTop, palette.surface, palette.chassisBottom)
            PlayerSkin.OBSIDIAN_GLASS -> listOf(Color(0xFF17161B), Color(0xFF0B0A0E), Color(0xFF050507))
            PlayerSkin.PIXEL_HANDHELD -> listOf(Color(0xFF211C3B), Color(0xFF121024), Color(0xFF090814))
        }
    }
    val chassisCorner = if (playerSkin == PlayerSkin.PIXEL_HANDHELD) 22.dp else 36.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = 28.dp)
            .testTag("now_playing_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal top hardware bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("player_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.textPrimary
                )
            }
            Text(
                text = track?.album?.uppercase() ?: "NOW PLAYING",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                letterSpacing = 1.6.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            IconButton(
                onClick = onOpenEqualizer,
                modifier = Modifier.testTag("player_eq_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = "Equalizer",
                    tint = palette.accent
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // 3D-inspired Physical Retro Music Device Chassis
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (tiltEnabled && !reducedMotion) {
                        rotationX = tiltX
                        rotationY = tiltY
                        cameraDistance = 14f * density
                    }
                }
                .pointerInput(tiltEnabled, reducedMotion) {
                    if (!tiltEnabled || reducedMotion) return@pointerInput
                    detectDragGestures(
                        onDragEnd = { tiltX = 0f; tiltY = 0f },
                        onDragCancel = { tiltX = 0f; tiltY = 0f },
                        onDrag = { _, dragAmount ->
                            tiltY = (tiltY + dragAmount.x * 0.03f).coerceIn(-6f, 6f)
                            tiltX = (tiltX - dragAmount.y * 0.03f).coerceIn(-5f, 5f)
                        }
                    )
                }
                .shadow(
                    elevation = 24.dp,
                    shape = RoundedCornerShape(chassisCorner),
                    ambientColor = palette.accent.copy(alpha = 0.25f),
                    spotColor = Color.Black
                )
                .clip(RoundedCornerShape(chassisCorner))
                .background(Brush.verticalGradient(chassisColors))
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.chassisRim.copy(alpha = 0.85f),
                            palette.border.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.6f)
                        )
                    ),
                    shape = RoundedCornerShape(chassisCorner)
                )
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Glossy iPod Display Bezel — Dedicated Real-Time Visualizer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(252.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF040307),
                                    palette.screenBg,
                                    palette.accent.copy(alpha = 0.06f)
                                )
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            color = if (playback.isPlaying) palette.accent.copy(alpha = 0.45f) else palette.border,
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable { cycleVisualizerMode() }
                        .testTag("player_display_screen"),
                    contentAlignment = Alignment.Center
                ) {
                    if (track == null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Rounded.Album,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "No track loaded",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textSecondary
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            VisualizerCanvas(
                                analysis = analysis,
                                mode = visualizerMode,
                                intensity = 1.05f,
                                isPlaying = playback.isPlaying
                            )
                        }

                        // Subtle format badge top-right
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.62f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (track.bitrateKbps > 0)
                                    "${track.format} • ${track.bitrateKbps}k"
                                else track.format,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }

                        // Subtle VIZ mode indicator bottom-center
                        Text(
                            text = "VIZ • ${visualizerMode.label.uppercase()}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = palette.accent,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.62f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Track Title & Artist + Heart button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = track?.title ?: "Select a Track",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track?.artist ?: "No audio loaded",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("player_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove favorite" else "Add to favorites",
                            tint = if (isFavorite) palette.highlight else palette.textSecondary
                        )
                    }
                }

                // Slim Precision Progress Bar & Timecodes
                val dur = playback.durationMs.coerceAtLeast(1L)
                val pos = playback.positionMs.coerceIn(0L, dur)
                Slider(
                    value = pos.toFloat() / dur.toFloat(),
                    onValueChange = { frac -> onSeek((frac * dur).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.surfaceElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_seek_slider")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTimeMs(pos),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        text = if (playback.queue.isNotEmpty())
                            "${playback.currentIndex + 1} of ${playback.queue.size}"
                        else "0 of 0",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = palette.textSecondary.copy(alpha = 0.8f)
                    )
                    Text(
                        text = if (showRemainingTime) "-${formatTimeMs(dur - pos)}" else formatTimeMs(dur),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = palette.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showRemainingTime = !showRemainingTime }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Interactive Click Wheel flanked by corner mode buttons
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    // Upper Left: Repeat
                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .testTag("player_repeat_button")
                    ) {
                        Icon(
                            imageVector = if (playback.repeatMode == RepeatModeState.ONE)
                                Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat mode ${playback.repeatMode.label}",
                            tint = if (playback.repeatMode != RepeatModeState.OFF)
                                palette.accent else palette.textSecondary
                        )
                    }

                    // Upper Right: Shuffle
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("player_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playback.shuffleEnabled) palette.accent else palette.textSecondary
                        )
                    }

                    // Signature Angular-Gesture Click Wheel
                    ClickWheel(
                        isPlaying = playback.isPlaying,
                        skin = wheelSkin,
                        hapticsEnabled = hapticsEnabled,
                        wheelSize = 224.dp,
                        topLabel = "MENU",
                        onMenuClick = onBack,
                        onPrevClick = onPrev,
                        onNextClick = onNext,
                        onPlayPauseClick = onTogglePlayPause,
                        onCenterClick = cycleVisualizerMode,
                        onCenterLongPress = { showQueueSheet = true },
                        onWheelScroll = onWheelScroll
                    )

                    // Lower Left: Cycle visualizer mode
                    IconButton(
                        onClick = cycleVisualizerMode,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .testTag("player_viz_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Switch visualizer mode",
                            tint = palette.accent
                        )
                    }

                    // Lower Right: Queue
                    IconButton(
                        onClick = { showQueueSheet = true },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .testTag("player_queue_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Playback queue",
                            tint = palette.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Volume Control Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Volume",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Slider(
                        value = playback.volume,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.textPrimary,
                            activeTrackColor = palette.secondaryAccent,
                            inactiveTrackColor = palette.surfaceElevated
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_volume_slider")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onOpenVisualizer,
                        modifier = Modifier.testTag("player_open_visualizer")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Full screen visualizer",
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Spin wheel to scrub  •  Tap screen or center to switch VIZ  •  Hold center for queue",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            color = palette.textSecondary.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
    }

    // Playback Queue Sheet
    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = palette.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "PLAYBACK QUEUE (${playback.queue.size})",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp,
                    color = palette.accent
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    itemsIndexed(playback.queue) { idx, qTrack ->
                        val isCurrent = idx == playback.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCurrent) palette.surfaceElevated else Color.Transparent)
                                .clickable {
                                    onJumpQueue(idx)
                                    showQueueSheet = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = if (isCurrent) palette.accent else palette.textSecondary,
                                modifier = Modifier.width(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = qTrack.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) palette.accent else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = qTrack.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                            if (playback.queue.size > 1) {
                                IconButton(onClick = { onRemoveQueue(idx) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove from queue",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
