package com.cartridge.hub.domain.service

import com.cartridge.hub.domain.model.DefaultLaunchProfile
import com.cartridge.hub.domain.model.GameProfile
import com.cartridge.hub.domain.model.PreLaunchState
import kotlinx.coroutines.flow.Flow

interface SystemSettingsController {
    fun getMaxMediaVolume(): Int
    fun getCurrentMediaVolume(): Int
    fun setMediaVolume(level: Int)
    fun isHeadphoneOutputActive(): Boolean

    fun hasDndPermission(): Boolean
    fun getCurrentInterruptionFilter(): Int?
    fun setDndEnabled(enabled: Boolean)
    fun setInterruptionFilter(filter: Int)

    fun hasWriteSettingsPermission(): Boolean
    fun getCurrentBrightnessMode(): Int?
    fun getCurrentBrightness(): Int?
    fun setBrightness(mode: Int, brightness: Int)
}

interface PreLaunchStateStore {
    suspend fun savePreLaunchState(state: PreLaunchState)
    suspend fun getPreLaunchState(): PreLaunchState?
    suspend fun clearPreLaunchState()
}

interface DefaultProfileStore {
    val defaultLaunchProfile: Flow<DefaultLaunchProfile>
    suspend fun getDefaultLaunchProfile(): DefaultLaunchProfile
}

interface ProfileNotificationManager {
    fun hasNotificationPermission(): Boolean
    fun showActiveProfileNotification(gameTitle: String)
    fun dismissActiveProfileNotification()
}

interface ProfileOrchestrator {
    suspend fun applyProfileForLaunch(packageName: String, profile: GameProfile?)
    suspend fun restoreIfNeeded(): Boolean
    suspend fun hasPendingRestore(): Boolean
}
