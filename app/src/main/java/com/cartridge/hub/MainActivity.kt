package com.cartridge.hub

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.cartridge.hub.data.local.PreferencesManager
import com.cartridge.hub.data.local.ThemeMode
import com.cartridge.hub.data.service.GameDiscoveryManager
import com.cartridge.hub.domain.service.ProfileOrchestrator
import com.cartridge.hub.ui.navigation.CartridgeApp
import com.cartridge.hub.ui.theme.CartridgeTheme
import com.cartridge.hub.ui.theme.isDarkThemeActive
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var profileOrchestrator: ProfileOrchestrator

    @Inject
    lateinit var gameDiscoveryManager: GameDiscoveryManager

    @Inject
    lateinit var preferencesManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by preferencesManager.themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val useAmoledBlack by preferencesManager.useAmoledBlack
                .collectAsStateWithLifecycle(initialValue = true)
            val darkTheme = isDarkThemeActive(themeMode)

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            CartridgeTheme(
                themeMode = themeMode,
                useAmoledBlack = useAmoledBlack
            ) {
                CartridgeApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            profileOrchestrator.restoreIfNeeded()
            gameDiscoveryManager.syncInstalledApps()
        }
    }
}
