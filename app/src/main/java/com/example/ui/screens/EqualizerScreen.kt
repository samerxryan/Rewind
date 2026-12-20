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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.EqualizerState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalRetroBeatPalette

@Composable
fun EqualizerScreen(
    eqState: EqualizerState,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onTrebleChange: (Float) -> Unit,
    onBalanceChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val palette = LocalRetroBeatPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .padding(bottom = 140.dp)
            .testTag("equalizer_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Column {
                    Text("DSP AUDIO ENGINE", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, letterSpacing = 1.4.sp, color = palette.accent)
                    Text("Equalizer", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                }
            }
            Switch(
                checked = eqState.isEnabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF0A0810),
                    checkedTrackColor = palette.accent
                ),
                modifier = Modifier.testTag("eq_enable_switch")
            )
        }

        Spacer(Modifier.height(10.dp))

        // Honest hardware capability status banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surface)
                .border(1.dp, if (eqState.isSupported) palette.accent.copy(alpha = 0.4f) else palette.border, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (eqState.isSupported) Icons.Rounded.Equalizer else Icons.Rounded.Info,
                contentDescription = null,
                tint = if (eqState.isSupported) palette.accent else palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = eqState.supportMessage,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }

        Spacer(Modifier.height(16.dp))

        Text("PRESETS", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, letterSpacing = 1.4.sp, color = palette.textSecondary)
        Spacer(Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(EqualizerPreset.entries) { preset ->
                val active = preset == eqState.preset
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) palette.accent else palette.surface)
                        .border(1.dp, if (active) palette.accent else palette.border, RoundedCornerShape(14.dp))
                        .clickable { onSelectPreset(preset) }
                        .padding(horizontal = 16.dp)
                        .testTag("eq_preset_${preset.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color(0xFF0A0810) else palette.textPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Frequency Bands
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "FREQUENCY BANDS",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp,
                color = palette.accent
            )

            eqState.bandFrequenciesHz.forEachIndexed { idx, freqHz ->
                val level = eqState.bandLevelsMb.getOrElse(idx) { 0 }
                val freqLabel = if (freqHz >= 1000) "${freqHz / 1000} kHz" else "$freqHz Hz"
                val dbLabel = "%+.1f dB".format(level / 100f)

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(freqLabel, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = palette.textPrimary)
                        Text(dbLabel, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                    }
                    Slider(
                        value = level.toFloat(),
                        onValueChange = { onBandChange(idx, it.toInt()) },
                        valueRange = eqState.minLevelMb.toFloat()..eqState.maxLevelMb.toFloat(),
                        enabled = eqState.isEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.surfaceElevated
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Spatial & Tone Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "TONE & SPATIAL",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp,
                color = palette.accent
            )

            EffectSliderRow(
                label = "Bass Boost" + if (!eqState.bassBoostSupported) " (Not supported on device)" else "",
                valueLabel = "${eqState.bassBoostStrength / 10}%",
                value = eqState.bassBoostStrength.toFloat(),
                range = 0f..1000f,
                enabled = eqState.isEnabled && eqState.bassBoostSupported,
                onValueChange = { onBassBoostChange(it.toInt()) }
            )

            EffectSliderRow(
                label = "Treble Air",
                valueLabel = "%+.0f%%".format(eqState.trebleBoost * 100f),
                value = eqState.trebleBoost,
                range = -1f..1f,
                enabled = eqState.isEnabled,
                onValueChange = onTrebleChange
            )

            EffectSliderRow(
                label = "Spatial Virtualizer" + if (!eqState.virtualizerSupported) " (Not supported on device)" else "",
                valueLabel = "${eqState.virtualizerStrength / 10}%",
                value = eqState.virtualizerStrength.toFloat(),
                range = 0f..1000f,
                enabled = eqState.isEnabled && eqState.virtualizerSupported,
                onValueChange = { onVirtualizerChange(it.toInt()) }
            )

            EffectSliderRow(
                label = "Channel Balance (L / R)",
                valueLabel = when {
                    eqState.balance < -0.05f -> "L ${(kotlin.math.abs(eqState.balance) * 100).toInt()}"
                    eqState.balance > 0.05f -> "R ${(eqState.balance * 100).toInt()}"
                    else -> "CENTER"
                },
                value = eqState.balance,
                range = -1f..1f,
                enabled = eqState.isEnabled,
                onValueChange = onBalanceChange
            )
        }
    }
}

@Composable
private fun EffectSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalRetroBeatPalette.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = if (enabled) palette.textPrimary else palette.textSecondary)
            Text(valueLabel, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = if (enabled) palette.accent else palette.textSecondary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = palette.highlight,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.surfaceElevated
            )
        )
    }
}
