package com.soniq.music.ui.screens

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.soniq.music.domain.model.StreamingProviderInfo

@Composable
fun ProviderSetupScreen(
    provider: StreamingProviderInfo,
    statusMessage: String?,
    onSaveApiKey: (String) -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalSoniqGlass.current
    var apiKey by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 100.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("Provider Setup", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .liquidGlassCard(cornerRadius = 24.dp)
                .padding(20.dp)
        ) {
            Text(provider.name, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(provider.subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Spacer(Modifier.height(10.dp))
            Text(
                "Status: ${provider.authState.name.replace('_', ' ')}",
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent
            )

            Spacer(Modifier.height(14.dp))
            Text("Configuration Steps", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            provider.setupSteps.forEachIndexed { idx, step ->
                Text(
                    "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }

            if (provider.requiresCredentials) {
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Client ID / API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (apiKey.isNotBlank()) {
                            onSaveApiKey(apiKey.trim())
                            apiKey = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Encrypted Credential")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Disconnect & Remove Key")
                }
            }

            if (statusMessage != null) {
                Spacer(Modifier.height(12.dp))
                Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = palette.accent)
            }
        }
    }
}
