package com.soniq.music.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.soniq.music.BuildConfig
import com.soniq.music.core.theme.LocalSoniqGlass
import com.soniq.music.core.theme.liquidGlassCard
import com.soniq.music.core.util.FormatUtils
import com.soniq.music.domain.model.AccentColorOption
import com.soniq.music.domain.model.AppLanguage
import com.soniq.music.domain.model.AppThemeMode
import com.soniq.music.domain.model.UserPreferences
import com.soniq.music.permissions.AudioPermissionManager

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    totalTracks: Int,
    totalLibraryBytes: Long,
    backupStatus: String?,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetAccent: (AccentColorOption) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetGlassIntensity: (Float) -> Unit,
    onSetCrossfadeMs: (Int) -> Unit,
    onSetGapless: (Boolean) -> Unit,
    onSetNormalization: (Boolean) -> Unit,
    onSetAutoScan: (Boolean) -> Unit,
    onSetMinDuration: (Int) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenProviders: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalSoniqGlass.current
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackup(uri) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 110.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        }

        SettingsCard(title = "Appearance & Theme") {
            Text("Theme Mode", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { onSetTheme(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Accent Color", style = MaterialTheme.typography.labelLarge, color = palette.textMuted)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp)
            ) {
                AccentColorOption.entries.forEach { opt ->
                    FilterChip(
                        selected = prefs.accentOption == opt,
                        onClick = { onSetAccent(opt) },
                        label = { Text(opt.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text("Liquid Glass Intensity (${(prefs.glassIntensity * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Slider(value = prefs.glassIntensity, onValueChange = onSetGlassIntensity, valueRange = 0.3f..1.0f)

            ToggleRow("Reduced Motion", "Disable decorative motion effects", prefs.reducedMotion, onSetReducedMotion)
        }

        SettingsCard(title = "Language") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = prefs.language == AppLanguage.ENGLISH, onClick = { onSetLanguage(AppLanguage.ENGLISH) }, label = { Text("English") })
                FilterChip(selected = prefs.language == AppLanguage.BENGALI, onClick = { onSetLanguage(AppLanguage.BENGALI) }, label = { Text("বাংলা") })
                FilterChip(selected = prefs.language == AppLanguage.SYSTEM, onClick = { onSetLanguage(AppLanguage.SYSTEM) }, label = { Text("System") })
            }
        }

        SettingsCard(title = "Audio & Playback") {
            ActionRow("Equalizer & Audio Effects", "5-band EQ, Bass Boost, Virtualizer, Visualizer", onOpenEqualizer)
            Spacer(Modifier.height(6.dp))
            Text("Crossfade (${prefs.crossfadeMs / 1000}s)", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Slider(
                value = prefs.crossfadeMs.toFloat(),
                onValueChange = { onSetCrossfadeMs(it.toInt()) },
                valueRange = 0f..12000f
            )
            ToggleRow("Gapless Playback", "Keep continuous transitions between tracks", prefs.gaplessPlayback, onSetGapless)
            ToggleRow("Volume Normalization", "Uses LoudnessEnhancer where device-supported", prefs.volumeNormalization, onSetNormalization)
        }

        SettingsCard(title = "Library Scan & Streaming") {
            ToggleRow("Auto-Scan on Launch", "Scan MediaStore automatically when permitted", prefs.autoScanOnLaunch, onSetAutoScan)
            Spacer(Modifier.height(4.dp))
            Text("Minimum Track Duration (${prefs.minTrackDurationSec}s)", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Slider(
                value = prefs.minTrackDurationSec.toFloat(),
                onValueChange = { onSetMinDuration(it.toInt()) },
                valueRange = 1f..60f
            )
            ActionRow("Streaming Providers", "Configure Audius, Jamendo API, or Direct HTTPS", onOpenProviders)
            ActionRow("Notification Settings", "Manage lock-screen & playback notifications") {
                AudioPermissionManager.openNotificationSettings(context)
            }
        }

        SettingsCard(title = "Storage, Backup & Restore") {
            Text(
                "$totalTracks indexed local tracks · ${FormatUtils.formatFileSize(totalLibraryBytes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { exportLauncher.launch("soniq-backup.json") }, modifier = Modifier.weight(1f)) {
                    Text("Export Backup")
                }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.weight(1f)) {
                    Text("Restore")
                }
            }
            if (backupStatus != null) {
                Spacer(Modifier.height(8.dp))
                Text(backupStatus, style = MaterialTheme.typography.bodyMedium, color = palette.accent)
            }
        }

        SettingsCard(title = "Privacy & About SONIQ") {
            Text(
                "SONIQ stores your music library, playlists, favorites, EQ presets, and lyrics offline on your device. No analytics, tracking, or account creation is required for local playback. Optional streaming provider API keys are encrypted with Android Keystore.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(8.dp))
            Text("SONIQ · Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Text("Your Music. Your World.", style = MaterialTheme.typography.bodyMedium, color = palette.accent)
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    val palette = LocalSoniqGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 7.dp)
            .liquidGlassCard(cornerRadius = 22.dp)
            .padding(18.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalSoniqGlass.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    val palette = LocalSoniqGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.accent)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}
