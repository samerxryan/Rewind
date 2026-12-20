package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetroBeatPalette
import com.example.ui.theme.SilkscreenFamily
import com.example.ui.theme.WheelSkin
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Interactive angular-gesture iPod-inspired Click Wheel with 6 visual skins,
 * haptic ticks, glowing rotational thumb feedback, and quadrant + center controls.
 */
@Composable
fun ClickWheel(
    isPlaying: Boolean,
    skin: WheelSkin,
    hapticsEnabled: Boolean = true,
    wheelSize: Dp = 236.dp,
    topLabel: String = "MENU",
    onMenuClick: () -> Unit,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onCenterClick: () -> Unit,
    onCenterLongPress: (() -> Unit)? = null,
    onWheelScroll: (deltaSteps: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroBeatPalette.current
    val haptic = LocalHapticFeedback.current

    var touchAngleRad by remember { mutableStateOf<Float?>(null) }
    var wheelRotationDeg by remember { mutableFloatStateOf(0f) }
    var activeZone by remember { mutableStateOf<String?>(null) }
    var centerPressed by remember { mutableStateOf(false) }

    val centerScale by animateFloatAsState(
        targetValue = if (centerPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "center_scale"
    )

    val wheelColors = remember(skin, palette) {
        when (skin) {
            WheelSkin.CLASSIC_IPOD -> WheelVisualColors(
                outerTop = Color(0xFF2B2B2E),
                outerBottom = Color(0xFF1A1A1D),
                rim = Color(0xFF434349),
                centerTop = Color(0xFF3E3E44),
                centerBottom = Color(0xFF202024),
                iconTint = Color(0xFFE5E5EA),
                glow = palette.accent.copy(alpha = 0.35f)
            )
            WheelSkin.BLACK_CHROME -> WheelVisualColors(
                outerTop = Color(0xFF1D1D22),
                outerBottom = Color(0xFF070709),
                rim = Color(0xFF6B6B76),
                centerTop = Color(0xFF2B2B33),
                centerBottom = Color(0xFF0D0D11),
                iconTint = Color(0xFFF4F4F5),
                glow = Color.White.copy(alpha = 0.45f)
            )
            WheelSkin.PURPLE_NEON -> WheelVisualColors(
                outerTop = Color(0xFF1C1726),
                outerBottom = Color(0xFF0D0A14),
                rim = palette.accent,
                centerTop = Color(0xFF2A213B),
                centerBottom = Color(0xFF120E1B),
                iconTint = Color(0xFFF5F3FF),
                glow = palette.accent
            )
            WheelSkin.RETRO_PIXEL -> WheelVisualColors(
                outerTop = Color(0xFF1A1B33),
                outerBottom = Color(0xFF0D0D1E),
                rim = palette.highlight,
                centerTop = Color(0xFF2A2B4F),
                centerBottom = Color(0xFF12122A),
                iconTint = Color(0xFFEEF2FF),
                glow = palette.highlight
            )
            WheelSkin.CYBER_DECK -> WheelVisualColors(
                outerTop = Color(0xFF141821),
                outerBottom = Color(0xFF090B10),
                rim = Color(0xFF22D3EE),
                centerTop = Color(0xFF202836),
                centerBottom = Color(0xFF0E131B),
                iconTint = Color(0xFFECFEFF),
                glow = Color(0xFF22D3EE)
            )
            WheelSkin.MINIMAL_SILVER -> WheelVisualColors(
                outerTop = Color(0xFFD9DCE2),
                outerBottom = Color(0xFF9EA4B0),
                rim = Color(0xFFF1F5F9),
                centerTop = Color(0xFFE5E7EB),
                centerBottom = Color(0xFFB0B6C1),
                iconTint = Color(0xFF18181B),
                glow = palette.accent.copy(alpha = 0.65f)
            )
        }
    }

    val outerGlowAlpha = if (touchAngleRad != null || activeZone != null) 0.55f else 0.22f
    val labelFont = if (skin == WheelSkin.RETRO_PIXEL) SilkscreenFamily else JetBrainsMonoFamily

    Box(
        modifier = modifier
            .size(wheelSize)
            .testTag("click_wheel"),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient glow ring beneath wheel
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        wheelColors.glow.copy(alpha = outerGlowAlpha),
                        Color.Transparent
                    ),
                    radius = size.minDimension * 0.56f
                )
            )
        }

        // Outer tactile ring surface with angular drag gesture tracking
        Box(
            modifier = Modifier
                .fillMaxSize(0.95f)
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black,
                    spotColor = wheelColors.glow
                )
                .clip(CircleShape)
                .pointerInput(hapticsEnabled) {
                    var lastAngle: Float? = null
                    var accumulated = 0f
                    val stepThreshold = (PI / 9.0).toFloat() // 20 degrees per tick

                    detectDragGestures(
                        onDragStart = { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy)
                            val radius = size.width / 2f
                            if (dist >= radius * 0.34f) {
                                val angle = atan2(dy, dx)
                                lastAngle = angle
                                touchAngleRad = angle
                                accumulated = 0f
                            } else {
                                lastAngle = null
                            }
                        },
                        onDragEnd = {
                            lastAngle = null
                            touchAngleRad = null
                            accumulated = 0f
                        },
                        onDragCancel = {
                            lastAngle = null
                            touchAngleRad = null
                            accumulated = 0f
                        },
                        onDrag = { change, _ ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = change.position.x - cx
                            val dy = change.position.y - cy
                            val dist = hypot(dx, dy)
                            val radius = size.width / 2f
                            if (dist < radius * 0.28f) return@detectDragGestures

                            val currentAngle = atan2(dy, dx)
                            val prev = lastAngle
                            if (prev != null) {
                                var delta = currentAngle - prev
                                while (delta > PI) delta -= (2.0 * PI).toFloat()
                                while (delta < -PI) delta += (2.0 * PI).toFloat()

                                wheelRotationDeg += Math.toDegrees(delta.toDouble()).toFloat()
                                accumulated += delta

                                val steps = (accumulated / stepThreshold).toInt()
                                if (steps != 0) {
                                    accumulated -= steps * stepThreshold
                                    if (hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onWheelScroll(steps)
                                }
                            }
                            lastAngle = currentAngle
                            touchAngleRad = currentAngle
                            change.consume()
                        }
                    )
                }
                .pointerInput(hapticsEnabled) {
                    detectTapGestures(
                        onPress = { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy)
                            val radius = size.width / 2f
                            if (dist >= radius * 0.36f) {
                                val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
                                activeZone = when {
                                    deg in -135.0..-45.0 -> "MENU"
                                    deg in 45.0..135.0 -> "PLAY"
                                    deg in -45.0..45.0 -> "NEXT"
                                    else -> "PREV"
                                }
                            }
                            tryAwaitRelease()
                            activeZone = null
                        },
                        onTap = { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy)
                            val radius = size.width / 2f
                            if (dist < radius * 0.36f) return@detectTapGestures
                            val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            when {
                                deg in -135.0..-45.0 -> onMenuClick()
                                deg in 45.0..135.0 -> onPlayPauseClick()
                                deg in -45.0..45.0 -> onNextClick()
                                else -> onPrevClick()
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Recessed physical wheel gradient
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(wheelColors.outerTop, wheelColors.outerBottom)
                    ),
                    radius = r
                )

                // Subtle brushed chrome / pixel tick ring
                if (skin == WheelSkin.RETRO_PIXEL || skin == WheelSkin.CYBER_DECK || skin == WheelSkin.PURPLE_NEON) {
                    val tickCount = if (skin == WheelSkin.RETRO_PIXEL) 24 else 36
                    for (i in 0 until tickCount) {
                        val a = Math.toRadians((i * (360f / tickCount) + wheelRotationDeg * 0.45f).toDouble())
                        val rIn = r * 0.86f
                        val rOut = r * 0.92f
                        drawLine(
                            color = wheelColors.rim.copy(alpha = if (i % 3 == 0) 0.45f else 0.16f),
                            start = Offset(center.x + (cos(a) * rIn).toFloat(), center.y + (sin(a) * rIn).toFloat()),
                            end = Offset(center.x + (cos(a) * rOut).toFloat(), center.y + (sin(a) * rOut).toFloat()),
                            strokeWidth = if (skin == WheelSkin.RETRO_PIXEL) 3.dp.toPx() else 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    // Subtle concentric machined ring sheen
                    drawCircle(
                        color = Color.White.copy(alpha = 0.06f),
                        radius = r * 0.82f,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Active quadrant press highlight
                activeZone?.let { zone ->
                    val startAngle = when (zone) {
                        "MENU" -> -135f
                        "NEXT" -> -45f
                        "PLAY" -> 45f
                        else -> 135f
                    }
                    drawArc(
                        color = wheelColors.glow.copy(alpha = 0.24f),
                        startAngle = startAngle,
                        sweepAngle = 90f,
                        useCenter = true,
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height)
                    )
                }

                // Outer crisp rim border
                drawCircle(
                    color = wheelColors.rim.copy(alpha = if (touchAngleRad != null) 0.95f else 0.55f),
                    radius = r - 1.5.dp.toPx(),
                    style = Stroke(width = if (skin == WheelSkin.PURPLE_NEON) 2.dp.toPx() else 1.4.dp.toPx())
                )

                // Active thumb rotational glow dot + arc indicator
                touchAngleRad?.let { angle ->
                    val deg = Math.toDegrees(angle.toDouble()).toFloat()
                    drawArc(
                        color = wheelColors.glow.copy(alpha = 0.85f),
                        startAngle = deg - 18f,
                        sweepAngle = 36f,
                        useCenter = false,
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val dotR = r * 0.68f
                    drawCircle(
                        color = wheelColors.glow,
                        radius = 6.dp.toPx(),
                        center = Offset(
                            center.x + cos(angle) * dotR,
                            center.y + sin(angle) * dotR
                        )
                    )
                }
            }

            // Quadrant Icons & MENU Label (visually centered inside 4 quadrants)
            val iconOffset = wheelSize * 0.31f

            Text(
                text = topLabel,
                fontFamily = labelFont,
                fontSize = if (skin == WheelSkin.RETRO_PIXEL) 10.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                color = wheelColors.iconTint.copy(alpha = if (activeZone == "MENU") 1f else 0.88f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = -iconOffset)
                    .testTag("wheel_menu_label")
                    .semantics { contentDescription = "Menu or back button" }
            )

            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous track",
                tint = wheelColors.iconTint.copy(alpha = if (activeZone == "PREV") 1f else 0.88f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = -iconOffset)
                    .size(26.dp)
            )

            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next track",
                tint = wheelColors.iconTint.copy(alpha = if (activeZone == "NEXT") 1f else 0.88f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = iconOffset)
                    .size(26.dp)
            )

            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = wheelColors.iconTint.copy(alpha = if (activeZone == "PLAY") 1f else 0.92f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = iconOffset)
                    .size(28.dp)
            )
        }

        // Tactile Center Select Button (minimum >= 48.dp guaranteed!)
        val centerSize = (wheelSize * 0.33f).coerceAtLeast(64.dp)
        Box(
            modifier = Modifier
                .size(centerSize)
                .graphicsLayer {
                    scaleX = centerScale
                    scaleY = centerScale
                }
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(wheelColors.centerTop, wheelColors.centerBottom)
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = if (centerPressed) wheelColors.glow else wheelColors.rim.copy(alpha = 0.65f),
                    shape = CircleShape
                )
                .testTag("wheel_center_button")
                .semantics { contentDescription = "Center select button" }
                .pointerInput(hapticsEnabled) {
                    detectTapGestures(
                        onPress = {
                            centerPressed = true
                            tryAwaitRelease()
                            centerPressed = false
                        },
                        onTap = {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onCenterClick()
                        },
                        onLongPress = {
                            if (onCenterLongPress != null) {
                                if (hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onCenterLongPress()
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Tiny subtle center LED dot
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPlaying) wheelColors.glow.copy(alpha = 0.9f)
                        else wheelColors.iconTint.copy(alpha = 0.18f)
                    )
            )
        }
    }
}

private data class WheelVisualColors(
    val outerTop: Color,
    val outerBottom: Color,
    val rim: Color,
    val centerTop: Color,
    val centerBottom: Color,
    val iconTint: Color,
    val glow: Color
)
