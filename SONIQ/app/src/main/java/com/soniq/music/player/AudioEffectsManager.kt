package com.soniq.music.player

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.media.audiofx.Visualizer
import com.soniq.music.database.SoniqDatabase
import com.soniq.music.database.entity.CustomEqPresetEntity
import com.soniq.music.domain.model.AudioEffectsState
import com.soniq.music.domain.model.AudioOutputInfo
import com.soniq.music.domain.model.EqBand
import com.soniq.music.domain.model.EqPreset
import com.soniq.music.permissions.AudioPermissionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Wraps real Android audio effects (Equalizer, BassBoost, Virtualizer, LoudnessEnhancer,
 * and Visualizer) bound to ExoPlayer's active audioSessionId.
 * Accurately reports hardware capability flags and never simulates fake DSP sliders.
 */
@Singleton
class AudioEffectsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: SoniqDatabase
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val eqPresetDao = database.eqPresetDao()
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var visualizer: Visualizer? = null

    private val _state = MutableStateFlow(AudioEffectsState(outputInfo = readOutputDevice()))
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    val builtInPresets: List<EqPreset> = listOf(
        EqPreset("normal", "Normal", listOf<Short>(0, 0, 0, 0, 0), 0, 0),
        EqPreset("bass", "Bass Boost", listOf<Short>(600, 450, 0, -50, 100), 650, 150),
        EqPreset("rock", "Rock", listOf<Short>(450, 250, -100, 300, 500), 300, 250),
        EqPreset("pop", "Pop", listOf<Short>(-100, 200, 450, 250, -50), 150, 200),
        EqPreset("classical", "Classical", listOf<Short>(400, 250, -100, 300, 400), 100, 350),
        EqPreset("jazz", "Jazz", listOf<Short>(350, 200, -150, 200, 450), 200, 300),
        EqPreset("electronic", "Electronic", listOf<Short>(550, 300, -50, 350, 550), 600, 400)
    )

    init {
        scope.launch {
            eqPresetDao.observeAll().collect { entities ->
                val custom = entities.map { entity ->
                    EqPreset(
                        id = entity.id,
                        name = entity.name,
                        bandLevelsMb = entity.bandLevelsCsv
                            .split(",")
                            .mapNotNull { it.trim().toShortOrNull() },
                        bassBoostStrength = entity.bassBoostStrength.toShort(),
                        virtualizerStrength = entity.virtualizerStrength.toShort(),
                        isCustom = true
                    )
                }
                _state.update { it.copy(customPresets = custom) }
            }
        }
    }

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (_state.value.audioSessionId == audioSessionId && equalizer != null) {
            refreshOutputDevice()
            return
        }
        releaseEffectsOnly()

        var eqSupported = false
        var bandsList = emptyList<EqBand>()
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = _state.value.isEnabled
                val range = bandLevelRange
                val count = numberOfBands
                bandsList = (0 until count).map { idx ->
                    val s = idx.toShort()
                    EqBand(
                        index = s,
                        centerFreqHz = getCenterFreq(s) / 1000,
                        minLevelMb = range[0],
                        maxLevelMb = range[1],
                        currentLevelMb = getBandLevel(s)
                    )
                }
                eqSupported = count > 0
            }
        }

        var bassSupported = false
        runCatching {
            bassBoost = BassBoost(0, audioSessionId).apply {
                bassSupported = strengthSupported
                enabled = _state.value.isEnabled && bassSupported
            }
        }

        var virtSupported = false
        runCatching {
            virtualizer = Virtualizer(0, audioSessionId).apply {
                virtSupported = strengthSupported
                enabled = _state.value.isEnabled && virtSupported
            }
        }

        var loudnessSupported = false
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                enabled = _state.value.loudnessGainMb > 0
                if (_state.value.loudnessGainMb > 0) {
                    setTargetGain(_state.value.loudnessGainMb)
                }
                loudnessSupported = true
            }
        }

        val hasVisPermission = AudioPermissionManager.hasRecordAudioPermission(context)
        val statusMsg = if (!eqSupported) {
            "This device does not expose a hardware Equalizer for the current audio session."
        } else null

        _state.update {
            it.copy(
                audioSessionId = audioSessionId,
                isEqualizerSupported = eqSupported,
                isBassBoostSupported = bassSupported,
                isVirtualizerSupported = virtSupported,
                isLoudnessSupported = loudnessSupported,
                isVisualizerPermissionGranted = hasVisPermission,
                isVisualizerSupported = hasVisPermission,
                bands = bandsList,
                outputInfo = readOutputDevice(),
                statusMessage = statusMsg
            )
        }
    }

    fun setVisualizerActive(active: Boolean) {
        val sessionId = _state.value.audioSessionId
        val granted = AudioPermissionManager.hasRecordAudioPermission(context)
        _state.update { it.copy(isVisualizerPermissionGranted = granted) }

        if (!active || !granted || sessionId <= 0) {
            runCatching { visualizer?.enabled = false }
            runCatching { visualizer?.release() }
            visualizer = null
            _state.update { it.copy(waveformBytes = emptyList(), isVisualizerSupported = granted) }
            return
        }

        runCatching {
            visualizer?.release()
            visualizer = Visualizer(sessionId).apply {
                captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(256)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            v: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform == null || waveform.isEmpty()) return
                            val bars = 32
                            val step = (waveform.size / bars).coerceAtLeast(1)
                            val normalized = (0 until bars).map { i ->
                                val sample = waveform[(i * step).coerceAtMost(waveform.lastIndex)].toInt() and 0xFF
                                (abs(sample - 128) / 128f).coerceIn(0.06f, 1.0f)
                            }
                            _state.update { it.copy(waveformBytes = normalized, isVisualizerSupported = true) }
                        }

                        override fun onFftDataCapture(
                            v: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) = Unit
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    true,
                    false
                )
                enabled = true
            }
        }.onFailure {
            _state.update {
                it.copy(
                    isVisualizerSupported = false,
                    statusMessage = "Live audio visualizer unavailable on this device output route."
                )
            }
        }
    }

    fun setEffectsEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && _state.value.isBassBoostSupported }
        runCatching { virtualizer?.enabled = enabled && _state.value.isVirtualizerSupported }
        _state.update { it.copy(isEnabled = enabled) }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val eq = equalizer ?: return
        val clamped = levelMb.coerceIn(eq.bandLevelRange[0], eq.bandLevelRange[1])
        runCatching { eq.setBandLevel(bandIndex, clamped) }
        _state.update { current ->
            current.copy(
                activePresetName = "Custom",
                bands = current.bands.map {
                    if (it.index == bandIndex) it.copy(currentLevelMb = clamped) else it
                }
            )
        }
    }

    fun setBassBoost(strength: Short) {
        val safe = strength.toInt().coerceIn(0, 1000).toShort()
        runCatching { bassBoost?.setStrength(safe) }
        _state.update { it.copy(bassBoostStrength = safe, activePresetName = "Custom") }
    }

    fun setVirtualizer(strength: Short) {
        val safe = strength.toInt().coerceIn(0, 1000).toShort()
        runCatching { virtualizer?.setStrength(safe) }
        _state.update { it.copy(virtualizerStrength = safe, activePresetName = "Custom") }
    }

    fun setLoudnessNormalization(enabled: Boolean) {
        val gain = if (enabled) 450 else 0
        runCatching {
            loudnessEnhancer?.setTargetGain(gain)
            loudnessEnhancer?.enabled = enabled
        }
        _state.update { it.copy(loudnessGainMb = gain) }
    }

    fun applyPreset(preset: EqPreset) {
        val eq = equalizer
        val currentBands = _state.value.bands
        if (eq != null && currentBands.isNotEmpty()) {
            val minMb = eq.bandLevelRange[0]
            val maxMb = eq.bandLevelRange[1]
            val updated = currentBands.mapIndexed { idx, band ->
                val rawLevel = preset.bandLevelsMb.getOrElse(idx) { 0.toShort() }
                val safeLevel = rawLevel.coerceIn(minMb, maxMb)
                runCatching { eq.setBandLevel(band.index, safeLevel) }
                band.copy(currentLevelMb = safeLevel)
            }
            _state.update { it.copy(bands = updated) }
        }
        val safeBass = preset.bassBoostStrength.toInt().coerceIn(0, 1000).toShort()
        val safeVirt = preset.virtualizerStrength.toInt().coerceIn(0, 1000).toShort()
        runCatching { bassBoost?.setStrength(safeBass) }
        runCatching { virtualizer?.setStrength(safeVirt) }
        _state.update {
            it.copy(
                activePresetName = preset.name,
                bassBoostStrength = safeBass,
                virtualizerStrength = safeVirt
            )
        }
    }

    fun resetEffects() {
        applyPreset(builtInPresets.first())
    }

    fun saveCustomPreset(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val s = _state.value
        val entity = CustomEqPresetEntity(
            id = UUID.randomUUID().toString(),
            name = clean,
            bandLevelsCsv = s.bands.joinToString(",") { it.currentLevelMb.toString() },
            bassBoostStrength = s.bassBoostStrength.toInt(),
            virtualizerStrength = s.virtualizerStrength.toInt(),
            createdAtMs = System.currentTimeMillis()
        )
        scope.launch {
            eqPresetDao.upsert(entity)
        }
        _state.update { it.copy(activePresetName = clean) }
    }

    fun deleteCustomPreset(id: String) {
        scope.launch { eqPresetDao.delete(id) }
    }

    fun refreshOutputDevice() {
        _state.update { it.copy(outputInfo = readOutputDevice()) }
    }

    private fun readOutputDevice(): AudioOutputInfo {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val preferred = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        } ?: outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }

        if (preferred == null) return AudioOutputInfo("System Output", "Default")
        val typeLabel = when (preferred.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headphones"
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Audio"
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Built-in Speaker"
            else -> "Audio Output"
        }
        val productName = preferred.productName?.toString()?.takeIf { it.isNotBlank() } ?: typeLabel
        val sampleRate = preferred.sampleRates.maxOrNull()
        return AudioOutputInfo(
            deviceName = productName,
            outputType = typeLabel,
            sampleRateHz = sampleRate
        )
    }

    private fun releaseEffectsOnly() {
        runCatching { visualizer?.release() }
        visualizer = null
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
        runCatching { virtualizer?.release() }
        virtualizer = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
    }

    fun release() {
        releaseEffectsOnly()
    }
}
