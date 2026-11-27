package com.cartridge.hub.ui.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.cartridge.hub.data.service.GameLauncher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WidgetLaunchActivity : ComponentActivity() {

    @Inject
    lateinit var gameLauncher: GameLauncher

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageName = intent?.getStringExtra(EXTRA_PACKAGE_NAME)
        if (packageName.isNullOrBlank()) {
            finish()
            return
        }

        lifecycleScope.launch {
            try {
                gameLauncher.launchGame(packageName)
            } finally {
                finish()
            }
        }
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "com.cartridge.hub.extra.PACKAGE_NAME"
    }
}
