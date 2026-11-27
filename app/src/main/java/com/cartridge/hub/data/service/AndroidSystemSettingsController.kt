package com.cartridge.hub.data.service

import android.app.NotificationManager
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import com.cartridge.hub.domain.service.SystemSettingsController
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidSystemSettingsController @Inject constructor(
    @ApplicationContext private val context: Context
) : SystemSettingsController {

    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val notificationManager: NotificationManager? by lazy {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    }

    override fun getMaxMediaVolume(): Int =
        audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15

    override fun getCurrentMediaVolume(): Int =
        audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0

    override fun setMediaVolume(level: Int) {
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, level.coerceIn(0, max), 0)
    }

    override fun isHeadphoneOutputActive(): Boolean {
        val am = audioManager ?: return false
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return outputs.any { device ->
            when (device.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> true
                else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    device.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
        }
    }

    override fun hasDndPermission(): Boolean =
        notificationManager?.isNotificationPolicyAccessGranted == true

    override fun getCurrentInterruptionFilter(): Int? {
        if (!hasDndPermission()) return null
        return notificationManager?.currentInterruptionFilter
    }

    override fun setDndEnabled(enabled: Boolean) {
        if (!hasDndPermission()) return
        val filter = if (enabled) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        setInterruptionFilter(filter)
    }

    override fun setInterruptionFilter(filter: Int) {
        if (!hasDndPermission()) return
        try {
            notificationManager?.setInterruptionFilter(filter)
        } catch (_: SecurityException) {
            // Permission may have been revoked mid-session; fail safely
        }
    }

    override fun hasWriteSettingsPermission(): Boolean =
        Settings.System.canWrite(context)

    override fun getCurrentBrightnessMode(): Int? {
        if (!hasWriteSettingsPermission()) return null
        return try {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE)
        } catch (_: Settings.SettingNotFoundException) {
            null
        }
    }

    override fun getCurrentBrightness(): Int? {
        if (!hasWriteSettingsPermission()) return null
        return try {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        } catch (_: Settings.SettingNotFoundException) {
            null
        }
    }

    override fun setBrightness(mode: Int, brightness: Int) {
        if (!hasWriteSettingsPermission()) return
        try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                mode
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                brightness.coerceIn(0, 255)
            )
        } catch (_: SecurityException) {
            // Permission may have been revoked mid-session; fail safely
        }
    }
}
