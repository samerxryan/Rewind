package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.EqualizerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages real Android AudioEffect hardware/software DSP attached to ExoPlayer's audioSessionId.
 * Transparently reports unsupported capabilities if the device HAL does not support an effect.
 */
class RetroBeatAudioEffects {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    fun attachToSession(sessionId: Int) {
        if (sessionId <= 0 || sessionId == currentSessionId) return
        release()
        currentSessionId = sessionId

        var eqSupported = false
        var eqFreqs = listOf(60, 230, 910, 3600, 14000)
        var eqMin = -1500
        var eqMax = 1500
        var eqLevels = List(5) { 0 }

        try {
            val eq = Equalizer(0, sessionId)
            val bands = eq.numberOfBands.toInt().coerceAtLeast(1)
            eqMin = eq.bandLevelRange[0].toInt()
            eqMax = eq.bandLevelRange[1].toInt()
            eqFreqs = (0 until bands).map { (eq.getCenterFreq(it.toShort()) / 1000).coerceAtLeast(20) }
            eqLevels = (0 until bands).map { eq.getBandLevel(it.toShort()).toInt() }
            eq.enabled = _state.value.isEnabled
            equalizer = eq
            eqSupported = true
        } catch (_: Exception) {
            equalizer = null
        }

        var bassSupported = false
        try {
            val bb = BassBoost(0, sessionId)
            bassSupported = bb.strengthSupported
            bb.enabled = _state.value.isEnabled && bassSupported
            if (bassSupported) {
                bb.setStrength(_state.value.bassBoostStrength.toShort().coerceIn(0, 1000))
            }
            bassBoost = bb
        } catch (_: Exception) {
            bassBoost = null
        }

        var virtSupported = false
        try {
            val vz = Virtualizer(0, sessionId)
            virtSupported = vz.strengthSupported
            vz.enabled = _state.value.isEnabled && virtSupported
            if (virtSupported) {
                vz.setStrength(_state.value.virtualizerStrength.toShort().coerceIn(0, 1000))
            }
            virtualizer = vz
        } catch (_: Exception) {
            virtualizer = null
        }

        val supportMsg = buildString {
            if (eqSupported) append("Hardware EQ active (${eqFreqs.size} bands)")
            else append("Device audio HAL does not expose Equalizer")
            if (!bassSupported) append(" • Bass Boost unavailable")
            if (!virtSupported) append(" • Spatializer unavailable")
        }

        _state.value = _state.value.copy(
            isSupported = eqSupported,
            bandFrequenciesHz = eqFreqs,
            bandLevelsMb = eqLevels,
            minLevelMb = eqMin,
            maxLevelMb = eqMax,
            bassBoostSupported = bassSupported,
            virtualizerSupported = virtSupported,
            supportMessage = supportMsg
        )

        if (_state.value.isEnabled && eqSupported) {
            applyPreset(_state.value.preset, forceEnable = true)
        }
    }

    fun setEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(isEnabled = enabled)
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && _state.value.bassBoostSupported }
        runCatching { virtualizer?.enabled = enabled && _state.value.virtualizerSupported }
    }

    fun applyPreset(preset: EqualizerPreset, forceEnable: Boolean? = null) {
        val st = _state.value
        val enabled = forceEnable ?: st.isEnabled
        val range = (st.maxLevelMb - st.minLevelMb) / 2f
        val newLevels = st.bandFrequenciesHz.indices.map { i ->
            val ratio = preset.bandRatios.getOrElse(i) { preset.bandRatios.lastOrNull() ?: 0f }
            val trebleAdj = if (i >= st.bandFrequenciesHz.size - 2) st.trebleBoost * 0.35f else 0f
            ((ratio + trebleAdj).coerceIn(-1f, 1f) * range).toInt()
        }
        val bass = (preset.bassBoost * 1000f).toInt().coerceIn(0, 1000)
        val virt = (preset.virtualizer * 1000f).toInt().coerceIn(0, 1000)

        _state.value = st.copy(
            isEnabled = enabled,
            preset = preset,
            bandLevelsMb = newLevels,
            bassBoostStrength = bass,
            virtualizerStrength = virt
        )
        pushHardwareLevels(enabled, newLevels, bass, virt)
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val st = _state.value
        if (bandIndex !in st.bandLevelsMb.indices) return
        val clamped = levelMb.coerceIn(st.minLevelMb, st.maxLevelMb)
        val updated = st.bandLevelsMb.toMutableList().apply { this[bandIndex] = clamped }
        _state.value = st.copy(
            preset = EqualizerPreset.CUSTOM,
            bandLevelsMb = updated
        )
        runCatching {
            equalizer?.setBandLevel(bandIndex.toShort(), clamped.toShort())
        }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.value = _state.value.copy(bassBoostStrength = clamped)
        runCatching {
            if (_state.value.bassBoostSupported) {
                bassBoost?.setStrength(clamped.toShort())
            }
        }
    }

    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.value = _state.value.copy(virtualizerStrength = clamped)
        runCatching {
            if (_state.value.virtualizerSupported) {
                virtualizer?.setStrength(clamped.toShort())
            }
        }
    }

    fun setTrebleBoost(value: Float) {
        val clamped = value.coerceIn(-1f, 1f)
        val st = _state.value
        val updated = st.bandLevelsMb.toMutableList()
        if (updated.isNotEmpty()) {
            val highIdx = updated.lastIndex
            val delta = ((clamped - st.trebleBoost) * (st.maxLevelMb * 0.45f)).toInt()
            updated[highIdx] = (updated[highIdx] + delta).coerceIn(st.minLevelMb, st.maxLevelMb)
            runCatching { equalizer?.setBandLevel(highIdx.toShort(), updated[highIdx].toShort()) }
        }
        _state.value = st.copy(trebleBoost = clamped, bandLevelsMb = updated)
    }

    fun setBalance(value: Float) {
        _state.value = _state.value.copy(balance = value.coerceIn(-1f, 1f))
    }

    fun restoreFromPrefs(
        enabled: Boolean,
        preset: EqualizerPreset,
        customCsv: String,
        bass: Int,
        virt: Int,
        treble: Float,
        balance: Float
    ) {
        val parsedLevels = customCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
        val st = _state.value
        val levels = if (preset == EqualizerPreset.CUSTOM && parsedLevels.isNotEmpty()) {
            List(st.bandFrequenciesHz.size) { i -> parsedLevels.getOrElse(i) { 0 } }
        } else {
            val range = (st.maxLevelMb - st.minLevelMb) / 2f
            List(st.bandFrequenciesHz.size) { i ->
                (preset.bandRatios.getOrElse(i) { 0f } * range).toInt()
            }
        }
        _state.value = st.copy(
            isEnabled = enabled,
            preset = preset,
            bandLevelsMb = levels,
            bassBoostStrength = bass.coerceIn(0, 1000),
            virtualizerStrength = virt.coerceIn(0, 1000),
            trebleBoost = treble.coerceIn(-1f, 1f),
            balance = balance.coerceIn(-1f, 1f)
        )
        pushHardwareLevels(enabled, levels, bass, virt)
    }

    private fun pushHardwareLevels(enabled: Boolean, levels: List<Int>, bass: Int, virt: Int) {
        runCatching {
            equalizer?.enabled = enabled
            levels.forEachIndexed { idx, mb ->
                equalizer?.setBandLevel(idx.toShort(), mb.toShort())
            }
        }
        runCatching {
            if (_state.value.bassBoostSupported) {
                bassBoost?.enabled = enabled
                bassBoost?.setStrength(bass.toShort().coerceIn(0, 1000))
            }
        }
        runCatching {
            if (_state.value.virtualizerSupported) {
                virtualizer?.enabled = enabled
                virtualizer?.setStrength(virt.toShort().coerceIn(0, 1000))
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        currentSessionId = 0
    }
}
