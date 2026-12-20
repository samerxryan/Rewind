package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.model.AudioAnalysisFrame
import com.example.domain.model.VisualizerMode
import com.example.ui.theme.LocalRetroBeatPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Real-time audio-reactive visualizer driven by ExoPlayer's decoded PCM AudioProcessor.
 */
@Composable
fun VisualizerCanvas(
    analysis: AudioAnalysisFrame,
    mode: VisualizerMode,
    intensity: Float = 0.85f,
    isPlaying: Boolean = false,
    accentColor: Color? = null,
    secondaryColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroBeatPalette.current
    val primary = accentColor ?: palette.accent
    val secondary = secondaryColor ?: palette.highlight

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val bars = analysis.bars
        val boost = intensity.coerceIn(0.25f, 1.5f)

        when (mode) {
            VisualizerMode.PIXEL_SPECTRUM -> {
                val count = bars.size
                val gap = 4.dp.toPx()
                val colW = ((w - gap * (count - 1)) / count).coerceAtLeast(3f)
                val maxRows = 14
                val rowGap = 3.dp.toPx()
                val rowH = ((h - rowGap * (maxRows - 1)) / maxRows).coerceAtLeast(2f)

                for (i in 0 until count) {
                    val level = (bars[i] * boost).coerceIn(0.05f, 1f)
                    val activeRows = (level * maxRows).toInt().coerceIn(if (isPlaying) 1 else 0, maxRows)
                    val x = i * (colW + gap)

                    // Subtle background grid blocks
                    for (r in 0 until maxRows) {
                        val y = h - ((r + 1) * rowH) - (r * rowGap)
                        val isActive = r < activeRows
                        val color = if (!isActive) {
                            Color.White.copy(alpha = 0.04f)
                        } else {
                            when {
                                r >= maxRows - 3 -> secondary
                                r >= maxRows / 2 -> primary
                                else -> palette.secondaryAccent
                            }
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, y),
                            size = Size(colW, rowH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }

            VisualizerMode.RETRO_BARS -> {
                val count = bars.size
                val gap = 5.dp.toPx()
                val barW = ((w - gap * (count - 1)) / count).coerceAtLeast(4f)
                val midY = h * 0.56f
                val brush = Brush.verticalGradient(
                    colors = listOf(secondary, primary, palette.secondaryAccent.copy(alpha = 0.7f)),
                    startY = 0f,
                    endY = h
                )
                for (i in 0 until count) {
                    val amp = (bars[i] * boost).coerceIn(0.04f, 1f)
                    val barH = (amp * h * 0.50f).coerceAtLeast(4.dp.toPx())
                    val x = i * (barW + gap)
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(x, midY - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                    // Mirrored reflection beneath horizon
                    drawRoundRect(
                        color = primary.copy(alpha = 0.24f),
                        topLeft = Offset(x, midY + 4.dp.toPx()),
                        size = Size(barW, barH * 0.45f),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
                drawLine(
                    color = primary.copy(alpha = 0.35f),
                    start = Offset(0f, midY + 1.dp.toPx()),
                    end = Offset(w, midY + 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }

            VisualizerMode.NEON_WAVE -> {
                val wave = analysis.waveform
                val centerY = h / 2f
                val path = Path()
                val glowPath = Path()
                val count = wave.size.coerceAtLeast(2)
                for (i in 0 until count) {
                    val x = (i.toFloat() / (count - 1)) * w
                    val sample = wave[i] * boost
                    val y = centerY - (sample * centerY * 0.9f)
                    if (i == 0) {
                        path.moveTo(x, y)
                        glowPath.moveTo(x, y)
                    } else {
                        path.lineTo(x, y)
                        glowPath.lineTo(x, y)
                    }
                }
                // Glow halo stroke
                drawPath(
                    path = glowPath,
                    color = primary.copy(alpha = 0.35f),
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                )
                // Crisp inner waveform
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(palette.secondaryAccent, primary, secondary)),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                // Subtle center axis ticks
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, centerY),
                    end = Offset(w, centerY),
                    strokeWidth = 1.dp.toPx()
                )
            }

            VisualizerMode.CYBER_ORBS -> {
                val cx = w / 2f
                val cy = h / 2f
                val baseR = minOf(w, h) * 0.24f
                val bass = (analysis.bassEnergy * boost).coerceIn(0f, 1f)

                // Ambient core glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.45f + bass * 0.3f),
                            secondary.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = baseR * (1.8f + bass * 0.5f)
                    ),
                    center = Offset(cx, cy),
                    radius = baseR * (1.8f + bass * 0.5f)
                )

                // Radial spectrum spokes
                val count = bars.size
                for (i in 0 until count) {
                    val angle = (i.toDouble() / count) * 2.0 * PI - (PI / 2.0)
                    val innerR = baseR * (0.95f + bass * 0.12f)
                    val len = (bars[i] * boost * baseR * 1.15f).coerceAtLeast(5.dp.toPx())
                    val sx = cx + (cos(angle) * innerR).toFloat()
                    val sy = cy + (sin(angle) * innerR).toFloat()
                    val ex = cx + (cos(angle) * (innerR + len)).toFloat()
                    val ey = cy + (sin(angle) * (innerR + len)).toFloat()

                    drawLine(
                        color = if (i % 3 == 0) secondary else primary,
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Inner ring
                drawCircle(
                    color = primary.copy(alpha = 0.8f),
                    radius = baseR * (0.85f + bass * 0.1f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}
