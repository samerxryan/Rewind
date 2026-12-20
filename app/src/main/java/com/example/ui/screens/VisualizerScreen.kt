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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AudioAnalysisFrame
import com.example.domain.model.VisualizerMode
import com.example.playback.PlaybackUiState
import com.example.ui.components.VisualizerCanvas
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetroBeatPalette

@Composable
fun VisualizerScreen(
    playback: PlaybackUiState,
    analysis: AudioAnalysisFrame,
    mode: VisualizerMode,
    intensity: Float,
    onBack: () -> Unit,
    onSelectMode: (VisualizerMode) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val palette = LocalRetroBeatPalette.current

    val colorThemes = remember(palette) {
        listOf(
            "Theme" to (palette.accent to palette.highlight),
            "Violet" to (Color(0xFFA855F7) to Color(0xFF22D3EE)),
            "Cyber" to (Color(0xFFF43F5E) to Color(0xFFA855F7)),
            "CRT" to (Color(0xFF34D399) to Color(0xFFFACC15))
        )
    }
    var selectedPaletteIdx by remember { mutableStateOf(0) }
    val activeColors = colorThemes[selectedPaletteIdx].second

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .padding(bottom = 110.dp)
            .testTag("visualizer_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "REAL-TIME PCM ENGINE",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp,
                    color = palette.accent
                )
                Text(
                    text = "Visualizer Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
            }
            Text(
                text = "RMS ${(analysis.rmsEnergy * 100).toInt()}%",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = if (playback.isPlaying) activeColors.first else palette.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surface)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        // Dedicated OLED Visualization Display Panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF040307),
                            palette.screenBg,
                            activeColors.first.copy(alpha = 0.08f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    color = if (playback.isPlaying) activeColors.first.copy(alpha = 0.55f) else palette.border,
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(18.dp)
        ) {
            VisualizerCanvas(
                analysis = analysis,
                mode = mode,
                intensity = intensity,
                isPlaying = playback.isPlaying,
                accentColor = activeColors.first,
                secondaryColor = activeColors.second
            )

            // Subtle track metadata watermark
            playback.currentTrack?.let { track ->
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.52f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Mode Switcher Pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(VisualizerMode.entries) { m ->
                val active = m == mode
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) activeColors.first else palette.surface)
                        .border(1.dp, if (active) activeColors.first else palette.border, RoundedCornerShape(14.dp))
                        .clickable { onSelectMode(m) }
                        .padding(horizontal = 16.dp)
                        .testTag("viz_mode_${m.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = m.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color(0xFF0A0810) else palette.textPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Colorway & Intensity Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                colorThemes.forEachIndexed { idx, (_, pair) ->
                    val selected = idx == selectedPaletteIdx
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color.White else palette.border,
                                shape = CircleShape
                            )
                            .clickable { selectedPaletteIdx = idx }
                    )
                }
            }
            Text(
                text = "GAIN ${(intensity * 100).toInt()}%",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = palette.textSecondary
            )
        }

        Slider(
            value = intensity,
            onValueChange = onIntensityChange,
            valueRange = 0.4f..1.5f,
            colors = SliderDefaults.colors(
                thumbColor = activeColors.first,
                activeTrackColor = activeColors.first,
                inactiveTrackColor = palette.surfaceElevated
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Compact Transport Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrev) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = palette.textPrimary, modifier = Modifier.size(28.dp))
            }
            Surface(
                onClick = onTogglePlayPause,
                shape = CircleShape,
                color = activeColors.first,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = Color(0xFF0A0810),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = palette.textPrimary, modifier = Modifier.size(28.dp))
            }
        }
    }
}
