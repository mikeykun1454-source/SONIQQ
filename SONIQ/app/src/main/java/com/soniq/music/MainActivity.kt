package com.soniq.music

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soniq.music.core.theme.SoniqTheme
import com.soniq.music.core.util.LocaleHelper
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.model.TrackSource
import com.soniq.music.navigation.SoniqAppRoot
import com.soniq.music.ui.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleExternalAudioIntent(intent)

        setContent {
            val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
            val dynamicAccent by mainViewModel.dynamicAccentColor.collectAsStateWithLifecycle()

            LaunchedEffect(prefs.language) {
                LocaleHelper.applyLanguage(prefs.language)
            }

            SoniqTheme(
                themeMode = prefs.themeMode,
                accentOption = prefs.accentOption,
                dynamicArtworkColor = dynamicAccent,
                reducedMotion = prefs.reducedMotion,
                glassIntensity = prefs.glassIntensity
            ) {
                SoniqAppRoot(mainViewModel = mainViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleExternalAudioIntent(intent)
    }

    private fun handleExternalAudioIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri: Uri = intent.data ?: return
        val displayName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
            ?.ifBlank { "Audio File" } ?: "Audio File"
        val externalTrack = Track(
            id = "ext_${uri.toString().hashCode()}",
            title = displayName,
            artist = "External Audio",
            album = "Opened File",
            contentUri = uri.toString(),
            source = TrackSource.LOCAL,
            providerName = "File Manager"
        )
        mainViewModel.playTrack(externalTrack, listOf(externalTrack))
    }
}
