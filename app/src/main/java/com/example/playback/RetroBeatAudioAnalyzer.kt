package com.example.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.domain.model.AudioAnalysisFrame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * In-pipeline PCM audio analyzer attached directly to ExoPlayer's AudioSink.
 * Produces real-time waveform, 24-band spectrum bars, bass energy, and RMS amplitude
 * directly from decoded audio with ZERO microphone permission required.
 */
@OptIn(UnstableApi::class)
class RetroBeatAudioAnalyzer : BaseAudioProcessor() {

    private val _analysis = MutableStateFlow(AudioAnalysisFrame())
    val analysis: StateFlow<AudioAnalysisFrame> = _analysis.asStateFlow()

    private val smoothedBars = FloatArray(BAR_COUNT)
    private val sampleBuffer = FloatArray(FRAME_SIZE)
    private var sampleWriteIdx = 0
    private var sampleRateHz = 44100
    private var channelCount = 2
    private var encoding = C.ENCODING_PCM_16BIT
    private var lastEmitNs = 0L

    // Logarithmically spaced center frequencies for 24 music spectrum bands
    private val bandFreqs = DoubleArray(BAR_COUNT) { idx ->
        val minF = 55.0
        val maxF = 11000.0
        minF * Math.pow(maxF / minF, idx.toDouble() / (BAR_COUNT - 1).toDouble())
    }

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat
    ): AudioProcessor.AudioFormat {
        sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        encoding = inputAudioFormat.encoding
        if (encoding != C.ENCODING_PCM_16BIT && encoding != C.ENCODING_PCM_FLOAT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val startPos = inputBuffer.position()
        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()

        // Inspect copy without mutating audio playback stream
        val readBuf = inputBuffer.duplicate()
        readBuf.position(startPos)
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = bytesPerSample * channelCount
        val totalFrames = (remaining / frameBytes).coerceAtLeast(0)
        val step = (totalFrames / 64).coerceAtLeast(1)

        var frame = 0
        while (frame < totalFrames && readBuf.position() + frameBytes <= readBuf.limit()) {
            val samplePos = readBuf.position() + (frame * frameBytes)
            if (samplePos + bytesPerSample > readBuf.limit()) break
            val mono = if (encoding == C.ENCODING_PCM_FLOAT) {
                readBuf.getFloat(samplePos).coerceIn(-1f, 1f)
            } else {
                (readBuf.getShort(samplePos).toFloat() / 32768f).coerceIn(-1f, 1f)
            }
            sampleBuffer[sampleWriteIdx] = mono
            sampleWriteIdx = (sampleWriteIdx + 1) % FRAME_SIZE
            frame += step
        }

        val nowNs = System.nanoTime()
        if (nowNs - lastEmitNs >= 33_000_000L) { // ~30 FPS analysis updates
            lastEmitNs = nowNs
            computeSpectrumFrame()
        }
    }

    private fun computeSpectrumFrame() {
        var sumSq = 0.0
        val wave = MutableList(WAVEFORM_COUNT) { 0f }
        val step = (FRAME_SIZE / WAVEFORM_COUNT).coerceAtLeast(1)
        for (i in 0 until FRAME_SIZE) {
            val s = sampleBuffer[(sampleWriteIdx + i) % FRAME_SIZE]
            sumSq += s * s
            if (i % step == 0 && i / step < WAVEFORM_COUNT) {
                wave[i / step] = s
            }
        }
        val rms = sqrt(sumSq / FRAME_SIZE).toFloat().coerceIn(0f, 1f)

        // Goertzel-style single-bin magnitude across 24 musical bands
        val bars = MutableList(BAR_COUNT) { 0f }
        val winN = 128
        var bassSum = 0f
        for (b in 0 until BAR_COUNT) {
            val omega = 2.0 * PI * bandFreqs[b] / (sampleRateHz / 2.0).coerceAtLeast(4000.0)
            var re = 0.0
            var im = 0.0
            for (n in 0 until winN) {
                val sampleIdx = (sampleWriteIdx - winN + n + FRAME_SIZE) % FRAME_SIZE
                val hann = 0.5 * (1.0 - cos(2.0 * PI * n / (winN - 1)))
                val x = sampleBuffer[sampleIdx] * hann
                val angle = omega * n
                re += x * cos(angle)
                im += x * sin(angle)
            }
            val mag = (sqrt(re * re + im * im) / (winN * 0.24)).toFloat()
            val weighted = (mag * (0.75f + (b.toFloat() / BAR_COUNT) * 0.65f) + rms * 0.35f)
                .coerceIn(0.04f, 1f)
            val prev = smoothedBars[b]
            val next = if (weighted > prev) {
                prev + (weighted - prev) * 0.55f
            } else {
                prev + (weighted - prev) * 0.22f
            }
            smoothedBars[b] = next.coerceIn(0.04f, 1f)
            bars[b] = smoothedBars[b]
            if (b < 5) bassSum += smoothedBars[b]
        }

        _analysis.value = AudioAnalysisFrame(
            bars = bars,
            waveform = wave,
            bassEnergy = (bassSum / 5f).coerceIn(0f, 1f),
            rmsEnergy = rms
        )
    }

    fun decayToIdle() {
        var changed = false
        val bars = MutableList(BAR_COUNT) { i ->
            val v = smoothedBars[i] * 0.8f
            smoothedBars[i] = if (v < 0.045f) 0.04f else v
            if (abs(smoothedBars[i] - v) > 0.001f || v > 0.045f) changed = true
            smoothedBars[i]
        }
        if (changed) {
            _analysis.value = AudioAnalysisFrame(
                bars = bars,
                waveform = List(WAVEFORM_COUNT) { 0f },
                bassEnergy = _analysis.value.bassEnergy * 0.7f,
                rmsEnergy = _analysis.value.rmsEnergy * 0.7f
            )
        }
    }

    companion object {
        private const val BAR_COUNT = 24
        private const val WAVEFORM_COUNT = 48
        private const val FRAME_SIZE = 256
    }
}
