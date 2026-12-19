package com.soniq.music.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.domain.model.AudioEffectsState
import com.soniq.music.domain.model.EqPreset
import com.soniq.music.ui.components.AudioVisualizerBars

@Composable
fun EqualizerScreen(
    state: AudioEffectsState,
    builtInPresets: List<EqPreset>,
    isPlaying: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onBandChange: (Short, Short) -> Unit,
    onBassBoostChange: (Short) -> Unit,
    onVirtualizerChange: (Short) -> Unit,
    onLoudnessChange: (Boolean) -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onReset: () -> Unit,
    onToggleVisualizer: (Boolean) -> Unit,
    onRefreshOutput: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalSoniqGlass.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }

    val visPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleVisualizer(granted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 110.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text("Equalizer & Audio", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            }
            Switch(checked = state.isEnabled, onCheckedChange = onToggleEnabled)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .liquidGlassCard(cornerRadius = 22.dp)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Audio Output", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
                    Text("${state.outputInfo.deviceName} · ${state.outputInfo.outputType}", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    state.outputInfo.sampleRateHz?.let {
                        Text("Reported max sample rate: ${it / 1000.0} kHz", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                }
                IconButton(onClick = onRefreshOutput) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh output", tint = palette.accent)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (state.statusMessage != null) {
            Text(
                state.statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        Text(
            "Presets",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (builtInPresets + state.customPresets).forEach { preset ->
                FilterChip(
                    selected = state.activePresetName == preset.name,
                    onClick = { onApplyPreset(preset) },
                    label = { Text(preset.name) },
                    trailingIcon = if (preset.isCustom) {
                        {
                            IconButton(
                                onClick = { onDeleteCustomPreset(preset.id) }
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete preset"
                                )
                            }
                        }
                    } else null
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .liquidGlassCard(cornerRadius = 22.dp)
                .padding(16.dp)
        ) {
            Text("Equalizer Bands", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(8.dp))
            if (!state.isEqualizerSupported || state.bands.isEmpty()) {
                Text(
                    "Start playing a track to attach the device Equalizer. Hardware support varies by manufacturer and audio session.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            } else {
                state.bands.forEach { band ->
                    val freqLabel = if (band.centerFreqHz >= 1000) "${band.centerFreqHz / 1000} kHz" else "${band.centerFreqHz} Hz"
                    val db = band.currentLevelMb / 100f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(freqLabel, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        Text(String.format("%+.1f dB", db), style = MaterialTheme.typography.bodyMedium, color = palette.accent)
                    }
                    Slider(
                        value = band.currentLevelMb.toFloat(),
                        onValueChange = { onBandChange(band.index, it.toInt().toShort()) },
                        valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
                        enabled = state.isEnabled
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("Reset") }
                Button(onClick = { showSaveDialog = true }, modifier = Modifier.weight(1f), enabled = state.bands.isNotEmpty()) {
                    Text("Save Preset")
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .liquidGlassCard(cornerRadius = 22.dp)
                .padding(16.dp)
        ) {
            Text(
                if (state.isBassBoostSupported) "Bass Boost (${state.bassBoostStrength / 10}%)" else "Bass Boost (Unavailable on device)",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Slider(
                value = state.bassBoostStrength.toFloat(),
                onValueChange = { onBassBoostChange(it.toInt().toShort()) },
                valueRange = 0f..1000f,
                enabled = state.isEnabled && state.isBassBoostSupported
            )

            Spacer(Modifier.height(10.dp))
            Text(
                if (state.isVirtualizerSupported) "Virtualizer (${state.virtualizerStrength / 10}%)" else "Virtualizer (Unavailable on device)",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Slider(
                value = state.virtualizerStrength.toFloat(),
                onValueChange = { onVirtualizerChange(it.toInt().toShort()) },
                valueRange = 0f..1000f,
                enabled = state.isEnabled && state.isVirtualizerSupported
            )

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Volume Normalization", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(
                        if (state.isLoudnessSupported) "Uses Android LoudnessEnhancer where available" else "Not supported on current session",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
                Switch(
                    checked = state.loudnessGainMb > 0,
                    enabled = state.isLoudnessSupported,
                    onCheckedChange = onLoudnessChange
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .liquidGlassCard(cornerRadius = 22.dp)
                .padding(16.dp)
        ) {
            Text("Live Audio Visualizer", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Android requires RECORD_AUDIO permission to capture the active playback waveform.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            AudioVisualizerBars(
                levels = state.waveformBytes,
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxWidth().height(44.dp)
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (state.isVisualizerPermissionGranted) {
                        onToggleVisualizer(state.waveformBytes.isEmpty())
                    } else {
                        visPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    when {
                        !state.isVisualizerPermissionGranted -> "Enable Live Waveform"
                        state.waveformBytes.isNotEmpty() -> "Stop Visualizer"
                        else -> "Start Visualizer"
                    }
                )
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Preset") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (presetName.isNotBlank()) {
                        onSaveCustomPreset(presetName.trim())
                        presetName = ""
                        showSaveDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } }
        )
    }
}
