package com.cartridge.hub.data.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cartridge.hub.domain.service.ProfileOrchestrator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RestoreProfileReceiver : BroadcastReceiver() {

    @Inject
    lateinit var profileOrchestrator: ProfileOrchestrator

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action != ACTION_RESTORE_PROFILE) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                profileOrchestrator.restoreIfNeeded()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_RESTORE_PROFILE = "com.cartridge.hub.action.RESTORE_PROFILE"
    }
}
