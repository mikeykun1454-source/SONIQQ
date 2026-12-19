package com.soniq.music.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.soniq.music.domain.model.AudioEffectsState
import com.soniq.music.domain.model.EqPreset
import com.soniq.music.player.AudioEffectsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val audioEffectsManager: AudioEffectsManager
) : ViewModel() {

    val state: StateFlow<AudioEffectsState> = audioEffectsManager.state
    val builtInPresets: List<EqPreset> = audioEffectsManager.builtInPresets

    fun setEffectsEnabled(enabled: Boolean) = audioEffectsManager.setEffectsEnabled(enabled)
    fun setBandLevel(bandIndex: Short, levelMb: Short) = audioEffectsManager.setBandLevel(bandIndex, levelMb)
    fun setBassBoost(strength: Short) = audioEffectsManager.setBassBoost(strength)
    fun setVirtualizer(strength: Short) = audioEffectsManager.setVirtualizer(strength)
    fun setLoudnessNormalization(enabled: Boolean) = audioEffectsManager.setLoudnessNormalization(enabled)
    fun applyPreset(preset: EqPreset) = audioEffectsManager.applyPreset(preset)
    fun resetEffects() = audioEffectsManager.resetEffects()
    fun saveCustomPreset(name: String) = audioEffectsManager.saveCustomPreset(name)
    fun deleteCustomPreset(id: String) = audioEffectsManager.deleteCustomPreset(id)
    fun setVisualizerActive(active: Boolean) = audioEffectsManager.setVisualizerActive(active)
    fun refreshOutputDevice() = audioEffectsManager.refreshOutputDevice()
}
