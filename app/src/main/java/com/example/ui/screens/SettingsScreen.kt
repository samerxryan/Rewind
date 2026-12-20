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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.RetroBeatPreferences
import com.example.ui.components.ClickWheel
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.FontStylePreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetroBeatPalette
import com.example.ui.theme.PlayerSkin
import com.example.ui.theme.WheelSkin

@Composable
fun SettingsScreen(
    prefs: RetroBeatPreferences,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onThemeSelect: (AppThemeStyle) -> Unit,
    onAccentSelect: (AccentPreset) -> Unit,
    onWheelSkinSelect: (WheelSkin) -> Unit,
    onPlayerSkinSelect: (PlayerSkin) -> Unit,
    onFontSelect: (FontStylePreset) -> Unit,
    onDynamicBgToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onClickSoundToggle: (Boolean) -> Unit,
    onBootAnimToggle: (Boolean) -> Unit,
    onReducedMotionToggle: (Boolean) -> Unit,
    onTiltToggle: (Boolean) -> Unit,
    onUserNameChange: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onRescanLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val palette = LocalRetroBeatPalette.current
    var nameDraft by remember(prefs.userDisplayName) { mutableStateOf(prefs.userDisplayName) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .padding(bottom = 150.dp)
            .testTag("settings_screen")
    ) {
        Text("CUSTOMIZATION STUDIO", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, letterSpacing = 1.6.sp, color = palette.accent)
        Text("Settings & Skins", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)

        Spacer(Modifier.height(18.dp))

        // Live Interactive Click-Wheel Skin Preview
        SettingsSectionCard("CLICK WHEEL SKIN") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                ClickWheel(
                    isPlaying = isPlaying,
                    skin = prefs.wheelSkin,
                    hapticsEnabled = prefs.hapticsEnabled,
                    wheelSize = 148.dp,
                    onMenuClick = {},
                    onPrevClick = {},
                    onNextClick = {},
                    onPlayPauseClick = {},
                    onCenterClick = {},
                    onWheelScroll = {}
                )
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(WheelSkin.entries) { skin ->
                    val selected = skin == prefs.wheelSkin
                    Column(
                        modifier = Modifier
                            .width(114.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.2f) else palette.surfaceElevated)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.accent else palette.border,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onWheelSkinSelect(skin) }
                            .padding(10.dp)
                            .testTag("wheel_skin_${skin.name.lowercase()}")
                    ) {
                        Text(skin.displayName, style = MaterialTheme.typography.titleSmall, color = if (selected) palette.accent else palette.textPrimary, maxLines = 1)
                        Text(skin.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Theme Selector
        SettingsSectionCard("DEVICE THEME") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(AppThemeStyle.entries) { theme ->
                    val selected = theme == prefs.themeStyle
                    Column(
                        modifier = Modifier
                            .width(126.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(theme.background)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) palette.accent else theme.chassisRim,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onThemeSelect(theme) }
                            .padding(12.dp)
                            .testTag("theme_option_${theme.name.lowercase()}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(theme.primaryAccent))
                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(theme.secondaryAccent))
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(theme.highlight))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(theme.displayName, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary, maxLines = 1)
                        Text(theme.subtitle, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary, maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Accent Color Swatches
        SettingsSectionCard("ACCENT GLOW") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(AccentPreset.entries) { preset ->
                    val selected = prefs.useCustomAccent && prefs.accentPreset == preset
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onAccentSelect(preset) }
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(preset.color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color(0xFF0A0810), modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(preset.displayName, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Player Chassis Skin & Typography
        SettingsSectionCard("PLAYER CHASSIS & FONTS") {
            Text("Device Shell", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerSkin.entries.forEach { skin ->
                    val selected = skin == prefs.playerSkin
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) palette.accent else palette.surfaceElevated)
                            .clickable { onPlayerSkinSelect(skin) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            skin.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color(0xFF0A0810) else palette.textPrimary,
                            maxLines = 1,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Typography Preset", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontStylePreset.entries.forEach { preset ->
                    val selected = preset == prefs.fontPreset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) palette.accent else palette.surfaceElevated)
                            .clickable { onFontSelect(preset) }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            preset.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color(0xFF0A0810) else palette.textPrimary,
                            maxLines = 1,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Experience & Tactile Toggles
        SettingsSectionCard("EXPERIENCE & MOTION") {
            SettingsToggleRow("Dynamic Artwork Backdrop", "Subtle background gradient from album cover", prefs.dynamicArtworkBg, onDynamicBgToggle)
            SettingsToggleRow("Click-Wheel Haptics", "Tactile vibration ticks while spinning", prefs.hapticsEnabled, onHapticsToggle)
            SettingsToggleRow("Mechanical Click Sound", "Classic subtle click audio feedback", prefs.clickSoundEnabled, onClickSoundToggle)
            SettingsToggleRow("3D Chassis Tilt Parallax", "Interactive drag tilt on player screen", prefs.deviceTiltEnabled, onTiltToggle)
            SettingsToggleRow("Retro Boot Sequence", "Short pixel-art startup animation", prefs.bootAnimationEnabled, onBootAnimToggle)
            SettingsToggleRow("Reduced Motion", "Minimize spinning and parallax effects", prefs.reducedMotion, onReducedMotionToggle)
        }

        Spacer(Modifier.height(14.dp))

        // Profile & Audio Tools
        SettingsSectionCard("DECK PROFILE & AUDIO") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = {
                        nameDraft = it
                        onUserNameChange(it)
                    },
                    label = { Text("Pilot greeting name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceElevated)
                        .clickable(onClick = onOpenEqualizer),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("Equalizer", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceElevated)
                        .clickable(onClick = onRescanLibrary),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("Rescan Audio", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalRetroBeatPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            color = palette.accent
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalRetroBeatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF0A0810),
                checkedTrackColor = palette.accent
            )
        )
    }
}
