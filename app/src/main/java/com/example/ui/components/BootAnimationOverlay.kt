package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetroBeatPalette
import kotlinx.coroutines.delay

/**
 * Short, tactile pixel-art boot sequence (<= 1.4s total, tap anywhere to skip).
 */
@Composable
fun BootAnimationOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val palette = LocalRetroBeatPalette.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing)
            )
            delay(220L)
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(320))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF040307))
                .clickable { onFinished() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Pixel equalizer startup glyph
                Canvas(
                    modifier = Modifier
                        .width(128.dp)
                        .height(48.dp)
                ) {
                    val bars = 12
                    val barW = size.width / (bars * 1.5f)
                    val gap = barW * 0.5f
                    val heights = listOf(0.28f, 0.55f, 0.90f, 0.65f, 0.42f, 1.0f, 0.78f, 0.5f, 0.85f, 0.6f, 0.38f, 0.25f)
                    val p = progress.value
                    for (i in 0 until bars) {
                        val revealed = ((p * 1.35f) - (i * 0.03f)).coerceIn(0f, 1f)
                        val segments = (heights[i] * revealed * 6).toInt().coerceAtLeast(1)
                        val segH = size.height / 7f
                        for (s in 0 until segments) {
                            val topY = size.height - ((s + 1) * segH)
                            val c = when {
                                s >= 4 -> palette.highlight
                                s >= 2 -> palette.accent
                                else -> palette.secondaryAccent
                            }
                            drawRoundRect(
                                color = c.copy(alpha = 0.2f + revealed * 0.8f),
                                topLeft = Offset(i * (barW + gap), topY),
                                size = Size(barW, segH * 0.72f),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                Image(
                    painter = painterResource(id = R.drawable.img_logo_rewind),
                    contentDescription = "Rewind logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(196.dp)
                        .graphicsLayer {
                            val s = 0.88f + (progress.value * 0.12f)
                            scaleX = s
                            scaleY = s
                            alpha = (progress.value * 1.6f).coerceIn(0f, 1f)
                        }
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "REWIND",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    color = Color.White
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "AUDIO DECK OS // MK-IV",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp,
                    color = palette.accent.copy(alpha = 0.9f)
                )

                Spacer(Modifier.height(28.dp))

                // Sleek thin pixel boot bar
                Canvas(
                    modifier = Modifier
                        .width(180.dp)
                        .height(6.dp)
                ) {
                    drawRoundRect(
                        color = Color(0xFF1F1C2A),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = palette.accent,
                        size = Size(size.width * progress.value, size.height),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "TAP TO SKIP",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = Color(0xFF5D596B),
                    letterSpacing = 1.5.sp
                )
            }
        }
    }
}
