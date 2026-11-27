package com.cartridge.hub.data.service

import android.content.Context
import android.content.Intent
import com.cartridge.hub.domain.repository.ProfileRepository
import com.cartridge.hub.domain.service.ProfileOrchestrator
import com.cartridge.hub.ui.widget.SlateGlanceWidget
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameLauncher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val profileRepository: ProfileRepository,
    private val profileOrchestrator: ProfileOrchestrator,
    private val gameDiscoveryManager: GameDiscoveryManager
) {
    suspend fun launchGame(packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

        if (launchIntent == null) {
            gameDiscoveryManager.handlePackageRemoved(packageName)
            SlateGlanceWidget.refreshAll(context)
            return false
        }

        val profile = profileRepository.getProfile(packageName)
        profileOrchestrator.applyProfileForLaunch(packageName, profile)

        return try {
            context.startActivity(launchIntent)
            SlateGlanceWidget.refreshAll(context)
            true
        } catch (_: Exception) {
            profileOrchestrator.restoreIfNeeded()
            false
        }
    }
}
