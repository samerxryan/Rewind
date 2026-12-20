package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalRetroBeatPalette

/**
 * Animated spinning vinyl record with concentric grooves, subtle holographic sheen,
 * center artwork label, and playback-aware tonearm rotation.
 */
@Composable
fun SpinningVinyl(
    artworkUri: String?,
    @DrawableRes fallbackRes: Int,
    isPlaying: Boolean,
    reducedMotion: Boolean = false,
    bassEnergy: Float = 0f,
    size: Dp = 200.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroBeatPalette.current
    var frozenAngle by remember { mutableFloatStateOf(0f) }

    val transition = rememberInfiniteTransition(label = "vinyl_spin")
    val spinDelta by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_angle"
    )
    val rotation = if (isPlaying && !reducedMotion) {
        frozenAngle = (spinDelta) % 360f
        spinDelta
    } else {
        frozenAngle
    }

    val pulseScale = if (isPlaying && !reducedMotion) 1f + (bassEnergy * 0.03f) else 1f

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer ambient violet glow
        if (isPlaying) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.28f + bassEnergy * 0.18f),
                            Color.Transparent
                        ),
                        radius = this.size.minDimension * 0.56f
                    )
                )
            }
        }

        // Rotating vinyl disc
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .shadow(18.dp, CircleShape, ambientColor = palette.accent, spotColor = palette.accent)
                .clip(CircleShape)
                .graphicsLayer { rotationZ = rotation },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                // Glossy obsidian base
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1E1D24),
                            Color(0xFF0A090C),
                            Color(0xFF17161C),
                            Color(0xFF060608)
                        ),
                        center = center,
                        radius = r
                    ),
                    radius = r
                )
                // Specular diagonal light sheen
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.12f),
                            Color.Transparent,
                            palette.accent.copy(alpha = 0.14f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    radius = r * 0.96f
                )
                // Concentric vinyl grooves
                for (i in 1..11) {
                    val grooveR = r * (0.44f + i * 0.048f)
                    drawCircle(
                        color = Color.White.copy(alpha = if (i % 3 == 0) 0.09f else 0.04f),
                        radius = grooveR,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                // Subtle glowing outer rim
                drawCircle(
                    color = if (isPlaying) palette.accent.copy(alpha = 0.65f) else palette.border,
                    radius = r * 0.985f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Album artwork center label
            Box(
                modifier = Modifier
                    .fillMaxSize(0.40f)
                    .clip(CircleShape)
                    .border(2.dp, palette.accent.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ArtworkImage(
                    artworkUri = artworkUri,
                    fallbackRes = fallbackRes,
                    contentDescription = "Vinyl record label artwork"
                )
                // Spindle hole
                Canvas(modifier = Modifier.size(12.dp)) {
                    drawCircle(color = Color(0xFF09090C), radius = this.size.minDimension / 2f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = this.size.minDimension / 2f,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }

        // Sleek minimal tonearm
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val pivot = Offset(this.size.width * 0.90f, this.size.height * 0.14f)
            val tip = if (isPlaying) {
                Offset(this.size.width * 0.68f, this.size.height * 0.56f)
            } else {
                Offset(this.size.width * 0.87f, this.size.height * 0.55f)
            }
            drawLine(
                color = Color(0xFFB4B4C2),
                start = pivot,
                end = tip,
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFF2B2B36),
                radius = 9.dp.toPx(),
                center = pivot
            )
            drawCircle(
                color = palette.accent,
                radius = 3.5.dp.toPx(),
                center = tip
            )
        }
    }
}
