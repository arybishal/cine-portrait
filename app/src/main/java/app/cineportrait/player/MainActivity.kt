package app.cineportrait.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.remember
import app.cineportrait.player.settings.SettingsStore
import app.cineportrait.player.ui.CinePortraitApp
import app.cineportrait.player.ui.theme.CinePortraitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings = remember { SettingsStore(applicationContext) }
            val themeMode = settings.themeMode.value
            val dark = when (themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            CinePortraitTheme(darkTheme = dark) {
                CinePortraitApp(settings)
            }
        }
    }
}
