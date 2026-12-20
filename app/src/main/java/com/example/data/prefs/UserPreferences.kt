package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.RepeatModeState
import com.example.domain.model.VisualizerMode
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.FontStylePreset
import com.example.ui.theme.PlayerSkin
import com.example.ui.theme.WheelSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "retrobeat_prefs")

data class RetroBeatPreferences(
    val themeStyle: AppThemeStyle = AppThemeStyle.PURPLE_NEON,
    val useCustomAccent: Boolean = false,
    val accentPreset: AccentPreset = AccentPreset.ELECTRIC_PURPLE,
    val wheelSkin: WheelSkin = WheelSkin.PURPLE_NEON,
    val playerSkin: PlayerSkin = PlayerSkin.RETRO_CHASSIS,
    val fontPreset: FontStylePreset = FontStylePreset.MODERN_TECH,
    val dynamicArtworkBg: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val clickSoundEnabled: Boolean = true,
    val bootAnimationEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val deviceTiltEnabled: Boolean = true,
    val showVinylMode: Boolean = false,
    val visualizerMode: VisualizerMode = VisualizerMode.PIXEL_SPECTRUM,
    val visualizerIntensity: Float = 0.85f,
    val eqEnabled: Boolean = false,
    val eqPreset: EqualizerPreset = EqualizerPreset.ELECTRONIC,
    val eqCustomBandsCsv: String = "0,0,0,0,0",
    val bassBoostStrength: Int = 350,
    val virtualizerStrength: Int = 250,
    val trebleBoost: Float = 0f,
    val balance: Float = 0f,
    val repeatMode: RepeatModeState = RepeatModeState.ALL,
    val shuffleEnabled: Boolean = false,
    val lastTrackId: String = "",
    val lastPositionMs: Long = 0L,
    val userDisplayName: String = "Pilot"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val USE_CUSTOM_ACCENT = booleanPreferencesKey("use_custom_accent")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val WHEEL_SKIN = stringPreferencesKey("wheel_skin")
        val PLAYER_SKIN = stringPreferencesKey("player_skin")
        val FONT_PRESET = stringPreferencesKey("font_preset")
        val DYNAMIC_ARTWORK_BG = booleanPreferencesKey("dynamic_artwork_bg")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val CLICK_SOUND_ENABLED = booleanPreferencesKey("click_sound_enabled")
        val BOOT_ANIMATION = booleanPreferencesKey("boot_animation")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val DEVICE_TILT = booleanPreferencesKey("device_tilt")
        val SHOW_VINYL_MODE = booleanPreferencesKey("show_vinyl_mode")
        val VISUALIZER_MODE = stringPreferencesKey("visualizer_mode")
        val VISUALIZER_INTENSITY = floatPreferencesKey("visualizer_intensity")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_CUSTOM_BANDS = stringPreferencesKey("eq_custom_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val TREBLE_BOOST = floatPreferencesKey("treble_boost")
        val BALANCE = floatPreferencesKey("balance")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val USER_NAME = stringPreferencesKey("user_name")
    }

    val preferences: Flow<RetroBeatPreferences> = context.dataStore.data.map { prefs ->
        RetroBeatPreferences(
            themeStyle = prefs[Keys.THEME_STYLE].enumOrDefault(AppThemeStyle.PURPLE_NEON),
            useCustomAccent = prefs[Keys.USE_CUSTOM_ACCENT] ?: false,
            accentPreset = prefs[Keys.ACCENT_PRESET].enumOrDefault(AccentPreset.ELECTRIC_PURPLE),
            wheelSkin = prefs[Keys.WHEEL_SKIN].enumOrDefault(WheelSkin.PURPLE_NEON),
            playerSkin = prefs[Keys.PLAYER_SKIN].enumOrDefault(PlayerSkin.RETRO_CHASSIS),
            fontPreset = prefs[Keys.FONT_PRESET].enumOrDefault(FontStylePreset.MODERN_TECH),
            dynamicArtworkBg = prefs[Keys.DYNAMIC_ARTWORK_BG] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            clickSoundEnabled = prefs[Keys.CLICK_SOUND_ENABLED] ?: true,
            bootAnimationEnabled = prefs[Keys.BOOT_ANIMATION] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            deviceTiltEnabled = prefs[Keys.DEVICE_TILT] ?: true,
            showVinylMode = prefs[Keys.SHOW_VINYL_MODE] ?: false,
            visualizerMode = prefs[Keys.VISUALIZER_MODE].enumOrDefault(VisualizerMode.PIXEL_SPECTRUM),
            visualizerIntensity = prefs[Keys.VISUALIZER_INTENSITY] ?: 0.85f,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPreset = prefs[Keys.EQ_PRESET].enumOrDefault(EqualizerPreset.ELECTRONIC),
            eqCustomBandsCsv = prefs[Keys.EQ_CUSTOM_BANDS] ?: "0,0,0,0,0",
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 350,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 250,
            trebleBoost = prefs[Keys.TREBLE_BOOST] ?: 0f,
            balance = prefs[Keys.BALANCE] ?: 0f,
            repeatMode = prefs[Keys.REPEAT_MODE].enumOrDefault(RepeatModeState.ALL),
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            lastTrackId = prefs[Keys.LAST_TRACK_ID] ?: "",
            lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
            userDisplayName = prefs[Keys.USER_NAME] ?: "Pilot"
        )
    }

    suspend fun setTheme(style: AppThemeStyle) = context.dataStore.edit {
        it[Keys.THEME_STYLE] = style.name
    }

    suspend fun setAccent(preset: AccentPreset, useCustom: Boolean) = context.dataStore.edit {
        it[Keys.ACCENT_PRESET] = preset.name
        it[Keys.USE_CUSTOM_ACCENT] = useCustom
    }

    suspend fun setWheelSkin(skin: WheelSkin) = context.dataStore.edit {
        it[Keys.WHEEL_SKIN] = skin.name
    }

    suspend fun setPlayerSkin(skin: PlayerSkin) = context.dataStore.edit {
        it[Keys.PLAYER_SKIN] = skin.name
    }

    suspend fun setFontPreset(preset: FontStylePreset) = context.dataStore.edit {
        it[Keys.FONT_PRESET] = preset.name
    }

    suspend fun setDynamicArtworkBg(enabled: Boolean) = context.dataStore.edit {
        it[Keys.DYNAMIC_ARTWORK_BG] = enabled
    }

    suspend fun setHapticsEnabled(enabled: Boolean) = context.dataStore.edit {
        it[Keys.HAPTICS_ENABLED] = enabled
    }

    suspend fun setClickSoundEnabled(enabled: Boolean) = context.dataStore.edit {
        it[Keys.CLICK_SOUND_ENABLED] = enabled
    }

    suspend fun setBootAnimationEnabled(enabled: Boolean) = context.dataStore.edit {
        it[Keys.BOOT_ANIMATION] = enabled
    }

    suspend fun setReducedMotion(enabled: Boolean) = context.dataStore.edit {
        it[Keys.REDUCED_MOTION] = enabled
    }

    suspend fun setDeviceTiltEnabled(enabled: Boolean) = context.dataStore.edit {
        it[Keys.DEVICE_TILT] = enabled
    }

    suspend fun setShowVinylMode(enabled: Boolean) = context.dataStore.edit {
        it[Keys.SHOW_VINYL_MODE] = enabled
    }

    suspend fun setVisualizerMode(mode: VisualizerMode) = context.dataStore.edit {
        it[Keys.VISUALIZER_MODE] = mode.name
    }

    suspend fun setVisualizerIntensity(value: Float) = context.dataStore.edit {
        it[Keys.VISUALIZER_INTENSITY] = value.coerceIn(0.25f, 1.5f)
    }

    suspend fun setEqState(
        enabled: Boolean,
        preset: EqualizerPreset,
        customBandsCsv: String,
        bassBoost: Int,
        virtualizer: Int,
        treble: Float,
        balance: Float
    ) = context.dataStore.edit {
        it[Keys.EQ_ENABLED] = enabled
        it[Keys.EQ_PRESET] = preset.name
        it[Keys.EQ_CUSTOM_BANDS] = customBandsCsv
        it[Keys.BASS_BOOST] = bassBoost.coerceIn(0, 1000)
        it[Keys.VIRTUALIZER] = virtualizer.coerceIn(0, 1000)
        it[Keys.TREBLE_BOOST] = treble.coerceIn(-1f, 1f)
        it[Keys.BALANCE] = balance.coerceIn(-1f, 1f)
    }

    suspend fun setPlaybackModes(repeat: RepeatModeState, shuffle: Boolean) = context.dataStore.edit {
        it[Keys.REPEAT_MODE] = repeat.name
        it[Keys.SHUFFLE_ENABLED] = shuffle
    }

    suspend fun setLastPlayback(trackId: String, positionMs: Long) = context.dataStore.edit {
        it[Keys.LAST_TRACK_ID] = trackId
        it[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
    }

    suspend fun setUserDisplayName(name: String) = context.dataStore.edit {
        it[Keys.USER_NAME] = name.trim().ifEmpty { "Pilot" }
    }

    private inline fun <reified T : Enum<T>> String?.enumOrDefault(default: T): T {
        if (this == null) return default
        return runCatching { enumValueOf<T>(this) }.getOrDefault(default)
    }
}
