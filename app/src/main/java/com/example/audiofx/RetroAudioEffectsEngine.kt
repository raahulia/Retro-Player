package com.example.audiofx

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.media.audiofx.Visualizer
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.core.model.AudioOutputInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.hypot
import kotlin.math.log10

data class EqualizerPreset(
    val name: String,
    val bandsDb: List<Float>,
)

data class AudioFxState(
    val audioSessionId: Int = 0,
    val eqEnabled: Boolean = false,
    val eqSupported: Boolean = false,
    val bassBoostSupported: Boolean = false,
    val virtualizerSupported: Boolean = false,
    val loudnessSupported: Boolean = false,
    val visualizerActive: Boolean = false,
    val hasRecordAudioPermission: Boolean = false,
    val bandFreqLabels: List<String> = listOf("60 Hz", "230 Hz", "910 Hz", "3.6k", "14k"),
    val minBandDb: Float = -12f,
    val maxBandDb: Float = 12f,
    val bandLevelsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val selectedPreset: String = "Flat",
    val bassBoostStrength: Float = 0f,
    val virtualizerStrength: Float = 0f,
    val channelBalance: Float = 0f,
    val volumeNormalization: Boolean = false,
    val mediaVolumeFraction: Float = 0.7f,
    val vuLevels: List<Float> = List(12) { 0f },
    val peakDbText: String = "IDLE",
    val outputInfo: AudioOutputInfo = AudioOutputInfo(),
)

class RetroAudioEffectsEngine(private val context: Context) {

    companion object {
        val BUILT_IN_PRESETS = listOf(
            EqualizerPreset("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
            EqualizerPreset("Warm Analog", listOf(3.5f, 2.0f, -0.5f, 1.5f, 3.0f)),
            EqualizerPreset("Bass Boost", listOf(6.0f, 4.0f, 0.5f, 0.0f, 1.0f)),
            EqualizerPreset("Vocal Clarity", listOf(-2.0f, 0.5f, 4.0f, 3.5f, 1.5f)),
            EqualizerPreset("Classical", listOf(3.0f, 1.5f, -1.0f, 2.0f, 3.5f)),
            EqualizerPreset("Dance", listOf(5.0f, 2.5f, 0.0f, 3.0f, 4.5f)),
            EqualizerPreset("Electronic", listOf(4.5f, 1.5f, -1.5f, 3.0f, 5.0f)),
            EqualizerPreset("Hip-Hop", listOf(5.5f, 3.5f, 0.0f, 1.0f, 2.0f)),
            EqualizerPreset("Jazz", listOf(2.5f, 1.0f, 2.0f, 2.5f, 2.0f)),
            EqualizerPreset("Pop", listOf(1.5f, 3.0f, 2.5f, 1.5f, 2.5f)),
            EqualizerPreset("Rock", listOf(4.0f, 2.0f, -1.5f, 3.0f, 4.5f)),
        )
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var visualizer: Visualizer? = null

    private val _state = MutableStateFlow(
        AudioFxState(
            hasRecordAudioPermission = checkRecordAudioPermission(),
            mediaVolumeFraction = readSystemVolumeFraction(),
            outputInfo = queryCurrentAudioOutput(),
        )
    )
    val state: StateFlow<AudioFxState> = _state.asStateFlow()

    private var visualizerRequested: Boolean = false
    private var playbackActive: Boolean = false

    fun refreshSystemAudioState() {
        _state.update {
            it.copy(
                hasRecordAudioPermission = checkRecordAudioPermission(),
                mediaVolumeFraction = readSystemVolumeFraction(),
                outputInfo = queryCurrentAudioOutput(),
            )
        }
    }

    fun setSystemVolumeFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * maxVol).toInt().coerceIn(0, maxVol)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        _state.update { it.copy(mediaVolumeFraction = readSystemVolumeFraction()) }
    }

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (_state.value.audioSessionId == audioSessionId && equalizer != null) {
            applyCurrentSettings()
            return
        }

        releaseEffectsOnly()

        var eqSupported = false
        var bassSupported = false
        var virtSupported = false
        var loudSupported = false
        var minDb = -12f
        var maxDb = 12f
        val freqLabels = mutableListOf<String>()

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            eqSupported = true
            val range = eq.bandLevelRange
            minDb = (range[0] / 100f).coerceIn(-15f, -6f)
            maxDb = (range[1] / 100f).coerceIn(6f, 15f)
            val bands = eq.numberOfBands.toInt().coerceAtMost(5)
            for (b in 0 until bands) {
                val hz = eq.getCenterFreq(b.toShort()) / 1000
                freqLabels += formatFreqLabel(hz)
            }
        }

        runCatching {
            val bb = BassBoost(0, audioSessionId)
            bassSupported = bb.strengthSupported
            bassBoost = bb
        }

        runCatching {
            val vz = Virtualizer(0, audioSessionId)
            virtSupported = vz.strengthSupported
            virtualizer = vz
        }

        runCatching {
            val le = LoudnessEnhancer(audioSessionId)
            loudSupported = true
            loudnessEnhancer = le
        }

        _state.update { current ->
            current.copy(
                audioSessionId = audioSessionId,
                eqSupported = eqSupported,
                bassBoostSupported = bassSupported,
                virtualizerSupported = virtSupported,
                loudnessSupported = loudSupported,
                minBandDb = minDb,
                maxBandDb = maxDb,
                bandFreqLabels = if (freqLabels.size == 5) freqLabels else current.bandFreqLabels,
                outputInfo = queryCurrentAudioOutput(),
            )
        }

        applyCurrentSettings()
        syncVisualizerState()
    }

    fun setPlaybackActive(isPlaying: Boolean) {
        playbackActive = isPlaying
        if (!isPlaying) {
            _state.update {
                it.copy(
                    vuLevels = List(12) { 0f },
                    peakDbText = "STANDBY",
                )
            }
        }
        syncVisualizerState()
    }

    fun applyPreferences(
        eqEnabled: Boolean,
        preset: String,
        bandsDb: List<Float>,
        bassBoostStrength: Float,
        virtualizerStrength: Float,
        channelBalance: Float,
        volumeNormalization: Boolean,
        visualizerEnabled: Boolean,
    ) {
        visualizerRequested = visualizerEnabled
        _state.update {
            it.copy(
                eqEnabled = eqEnabled,
                selectedPreset = preset,
                bandLevelsDb = if (bandsDb.size == 5) bandsDb else it.bandLevelsDb,
                bassBoostStrength = bassBoostStrength.coerceIn(0f, 1f),
                virtualizerStrength = virtualizerStrength.coerceIn(0f, 1f),
                channelBalance = channelBalance.coerceIn(-1f, 1f),
                volumeNormalization = volumeNormalization,
                hasRecordAudioPermission = checkRecordAudioPermission(),
            )
        }
        applyCurrentSettings()
        syncVisualizerState()
    }

    private fun applyCurrentSettings() {
        val st = _state.value

        runCatching {
            equalizer?.let { eq ->
                eq.enabled = st.eqEnabled
                val count = eq.numberOfBands.toInt().coerceAtMost(st.bandLevelsDb.size)
                val minMb = eq.bandLevelRange[0].toInt()
                val maxMb = eq.bandLevelRange[1].toInt()
                for (i in 0 until count) {
                    val targetMb = (st.bandLevelsDb[i] * 100f).toInt().coerceIn(minMb, maxMb)
                    eq.setBandLevel(i.toShort(), targetMb.toShort())
                }
            }
        }

        runCatching {
            bassBoost?.let { bb ->
                val enabled = st.eqEnabled && st.bassBoostStrength > 0.01f && st.bassBoostSupported
                bb.enabled = enabled
                if (enabled) {
                    bb.setStrength((st.bassBoostStrength * 1000f).toInt().coerceIn(0, 1000).toShort())
                }
            }
        }

        runCatching {
            virtualizer?.let { vz ->
                val enabled = st.eqEnabled && st.virtualizerStrength > 0.01f && st.virtualizerSupported
                vz.enabled = enabled
                if (enabled) {
                    vz.setStrength((st.virtualizerStrength * 1000f).toInt().coerceIn(0, 1000).toShort())
                }
            }
        }

        runCatching {
            loudnessEnhancer?.let { le ->
                le.enabled = st.volumeNormalization
                if (st.volumeNormalization) {
                    le.setTargetGain(320)
                }
            }
        }
    }

    private fun syncVisualizerState() {
        val hasPerm = checkRecordAudioPermission()
        val sessionId = _state.value.audioSessionId
        val shouldRun = hasPerm && visualizerRequested && playbackActive && sessionId > 0

        if (!shouldRun) {
            releaseVisualizer()
            _state.update {
                it.copy(
                    visualizerActive = false,
                    hasRecordAudioPermission = hasPerm,
                    peakDbText = when {
                        !playbackActive -> "STANDBY"
                        !hasPerm -> "MIC OFF"
                        !visualizerRequested -> "METER OFF"
                        else -> "IDLE"
                    },
                )
            }
            return
        }

        if (visualizer != null) return

        runCatching {
            val viz = Visualizer(sessionId).apply {
                captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int,
                        ) {
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (fft == null || fft.size < 4) return
                            val bins = 12
                            val levels = MutableList(bins) { 0f }
                            val pairs = fft.size / 2
                            val step = (pairs / bins).coerceAtLeast(1)
                            var maxMag = 0f

                            for (b in 0 until bins) {
                                var sum = 0f
                                val start = 1 + b * step
                                val end = (start + step).coerceAtMost(pairs)
                                for (k in start until end) {
                                    val r = fft[k * 2].toFloat()
                                    val im = fft[k * 2 + 1].toFloat()
                                    sum += hypot(r, im)
                                }
                                val avg = sum / (end - start).coerceAtLeast(1)
                                if (avg > maxMag) maxMag = avg
                                levels[b] = (avg / 64f).coerceIn(0f, 1f)
                            }
                            val db = if (maxMag <= 0.5f) -36.0 else (20.0 * log10((maxMag / 128.0).coerceAtLeast(0.01)))
                            val dbText = String.format(java.util.Locale.US, "%.1f dB", db)
                            _state.update {
                                it.copy(
                                    visualizerActive = true,
                                    vuLevels = levels,
                                    peakDbText = dbText,
                                )
                            }
                        }
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    false,
                    true,
                )
                enabled = true
            }
            visualizer = viz
            _state.update { it.copy(visualizerActive = true, hasRecordAudioPermission = true) }
        }.onFailure {
            releaseVisualizer()
            _state.update { it.copy(visualizerActive = false, peakDbText = "UNSUPPORTED") }
        }
    }

    private fun checkRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun readSystemVolumeFraction(): Float {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
    }

    private fun queryCurrentAudioOutput(): AudioOutputInfo {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val usbDevice = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
        }
        val btDevice = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
        val wiredDevice = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
        val chosen = usbDevice ?: btDevice ?: wiredDevice ?: devices.firstOrNull()
        val label = when {
            usbDevice != null -> "USB DAC"
            btDevice != null -> btDevice.productName?.toString()?.take(16)?.ifBlank { "Bluetooth" } ?: "Bluetooth"
            wiredDevice != null -> "Headphones"
            else -> "Speaker"
        }
        val rates = chosen?.sampleRates?.maxOrNull() ?: 48000
        val rateText = if (rates >= 1000) "${rates / 1000} KHZ" else "48 KHZ"
        return AudioOutputInfo(
            deviceName = label,
            sampleRateLabel = rateText,
            isExternalDacOrHeadset = usbDevice != null || btDevice != null || wiredDevice != null,
        )
    }

    private fun formatFreqLabel(hz: Int): String {
        return if (hz >= 1000) {
            val khz = hz / 1000f
            if (khz % 1f == 0f) "${khz.toInt()}k" else String.format(java.util.Locale.US, "%.1fk", khz)
        } else {
            "$hz Hz"
        }
    }

    private fun releaseVisualizer() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
    }

    private fun releaseEffectsOnly() {
        releaseVisualizer()
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }

    fun release() {
        releaseEffectsOnly()
    }
}
