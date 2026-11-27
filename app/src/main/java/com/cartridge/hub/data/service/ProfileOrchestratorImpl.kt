package com.cartridge.hub.data.service

import android.provider.Settings
import com.cartridge.hub.domain.model.DefaultLaunchProfile
import com.cartridge.hub.domain.model.EffectiveLaunchProfile
import com.cartridge.hub.domain.model.GameProfile
import com.cartridge.hub.domain.model.PreLaunchState
import com.cartridge.hub.domain.repository.GameRepository
import com.cartridge.hub.domain.service.DefaultProfileStore
import com.cartridge.hub.domain.service.PreLaunchStateStore
import com.cartridge.hub.domain.service.ProfileNotificationManager
import com.cartridge.hub.domain.service.ProfileOrchestrator
import com.cartridge.hub.domain.service.SystemSettingsController
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileOrchestratorImpl @Inject constructor(
    private val settingsController: SystemSettingsController,
    private val preLaunchStateStore: PreLaunchStateStore,
    private val defaultProfileStore: DefaultProfileStore,
    private val gameRepository: GameRepository,
    private val notificationManager: ProfileNotificationManager
) : ProfileOrchestrator {

    private val mutex = Mutex()

    override suspend fun applyProfileForLaunch(packageName: String, profile: GameProfile?) {
        val defaultProfile = defaultProfileStore.getDefaultLaunchProfile()
        val effective = resolveEffectiveProfile(profile, defaultProfile)

        val protectHeadphones = defaultProfile.skipVolumeOnHeadphones &&
            settingsController.isHeadphoneOutputActive()
        val targetVolume = if (protectHeadphones) null else effective.mediaVolumeLevel

        val hasAnyOverride = effective.autoDndEnabled ||
            targetVolume != null ||
            effective.brightnessLevel != null
        if (!hasAnyOverride) return

        mutex.withLock {
            // Preserve the original pre-launch state if one is already active (e.g., switching games)
            val existingState = preLaunchStateStore.getPreLaunchState()
            val capturedState = if (existingState != null) {
                existingState.copy(activeGamePackage = packageName)
            } else {
                PreLaunchState(
                    activeGamePackage = packageName,
                    originalInterruptionFilter = if (effective.autoDndEnabled && settingsController.hasDndPermission()) {
                        settingsController.getCurrentInterruptionFilter()
                    } else {
                        null
                    },
                    originalMediaVolume = if (targetVolume != null) {
                        settingsController.getCurrentMediaVolume()
                    } else {
                        null
                    },
                    originalBrightnessMode = if (effective.brightnessLevel != null && settingsController.hasWriteSettingsPermission()) {
                        settingsController.getCurrentBrightnessMode()
                    } else {
                        null
                    },
                    originalBrightness = if (effective.brightnessLevel != null && settingsController.hasWriteSettingsPermission()) {
                        settingsController.getCurrentBrightness()
                    } else {
                        null
                    }
                )
            }

            // Persist before mutating system state so process death is handled cleanly
            preLaunchStateStore.savePreLaunchState(capturedState)

            if (effective.autoDndEnabled && settingsController.hasDndPermission()) {
                settingsController.setDndEnabled(true)
            }

            if (targetVolume != null) {
                settingsController.setMediaVolume(targetVolume)
            }

            if (effective.brightnessLevel != null && settingsController.hasWriteSettingsPermission()) {
                settingsController.setBrightness(
                    mode = Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                    brightness = effective.brightnessLevel
                )
            }

            val gameTitle = gameRepository.getGame(packageName)?.displayTitle ?: packageName
            notificationManager.showActiveProfileNotification(gameTitle)
        }
    }

    override suspend fun restoreIfNeeded(): Boolean = mutex.withLock {
        val state = preLaunchStateStore.getPreLaunchState()
        if (state == null) {
            notificationManager.dismissActiveProfileNotification()
            return@withLock false
        }

        try {
            if (state.originalMediaVolume != null) {
                settingsController.setMediaVolume(state.originalMediaVolume)
            }

            if (state.originalInterruptionFilter != null && settingsController.hasDndPermission()) {
                settingsController.setInterruptionFilter(state.originalInterruptionFilter)
            }

            if (state.originalBrightness != null && settingsController.hasWriteSettingsPermission()) {
                val mode = state.originalBrightnessMode
                    ?: Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                settingsController.setBrightness(mode = mode, brightness = state.originalBrightness)
            }
        } finally {
            preLaunchStateStore.clearPreLaunchState()
            notificationManager.dismissActiveProfileNotification()
        }
        true
    }

    override suspend fun hasPendingRestore(): Boolean =
        preLaunchStateStore.getPreLaunchState() != null

    companion object {
        fun resolveEffectiveProfile(
            gameProfile: GameProfile?,
            defaultProfile: DefaultLaunchProfile
        ): EffectiveLaunchProfile {
            val autoDnd = when {
                gameProfile?.autoDndOverride != null -> gameProfile.autoDndOverride
                gameProfile?.autoDndEnabled == true -> true
                else -> defaultProfile.autoDndEnabled
            }
            val mediaVolume = gameProfile?.mediaVolumeLevel ?: defaultProfile.mediaVolumeLevel
            val brightness = gameProfile?.brightnessLevel ?: defaultProfile.brightnessLevel

            return EffectiveLaunchProfile(
                autoDndEnabled = autoDnd,
                mediaVolumeLevel = mediaVolume,
                brightnessLevel = brightness
            )
        }
    }
}
