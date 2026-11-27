package com.cartridge.hub.data.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.cartridge.hub.data.local.PreferencesManager
import com.cartridge.hub.domain.service.ProfileOrchestrator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScreenOffReceiver @Inject constructor(
    private val preferencesManager: PreferencesManager,
    private val profileOrchestrator: ProfileOrchestrator
) : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action != Intent.ACTION_SCREEN_OFF) return
        val pendingResult = goAsync()
        scope.launch {
            try {
                if (preferencesManager.getRestoreProfileOnScreenOff() &&
                    profileOrchestrator.hasPendingRestore()
                ) {
                    profileOrchestrator.restoreIfNeeded()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun createIntentFilter(): IntentFilter = IntentFilter(Intent.ACTION_SCREEN_OFF)
    }
}
