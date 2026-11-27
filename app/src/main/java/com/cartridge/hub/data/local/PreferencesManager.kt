package com.cartridge.hub.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cartridge.hub.domain.model.DefaultLaunchProfile
import com.cartridge.hub.domain.model.PreLaunchState
import com.cartridge.hub.domain.service.DefaultProfileStore
import com.cartridge.hub.domain.service.PreLaunchStateStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class CardLayoutStyle {
    SQUARE,
    POSTER
}

private val Context.cartridgeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cartridge_preferences"
)

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) : PreLaunchStateStore, DefaultProfileStore {
    private object Keys {
        val ACTIVE_GAME_PACKAGE = stringPreferencesKey("active_game_package")
        val ORIGINAL_INTERRUPTION_FILTER = intPreferencesKey("original_interruption_filter")
        val ORIGINAL_MEDIA_VOLUME = intPreferencesKey("original_media_volume")
        val ORIGINAL_BRIGHTNESS_MODE = intPreferencesKey("original_brightness_mode")
        val ORIGINAL_BRIGHTNESS = intPreferencesKey("original_brightness")
        val CAPTURED_AT = longPreferencesKey("captured_at")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_AMOLED_BLACK = booleanPreferencesKey("use_amoled_black")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val CARD_LAYOUT_STYLE = stringPreferencesKey("card_layout_style")

        val DEFAULT_AUTO_DND_ENABLED = booleanPreferencesKey("default_auto_dnd_enabled")
        val DEFAULT_MEDIA_VOLUME = intPreferencesKey("default_media_volume")
        val DEFAULT_BRIGHTNESS = intPreferencesKey("default_brightness")
        val SKIP_VOLUME_ON_HEADPHONES = booleanPreferencesKey("skip_volume_on_headphones")
        val RESTORE_PROFILE_ON_SCREEN_OFF = booleanPreferencesKey("restore_profile_on_screen_off")
    }

    val themeMode: Flow<ThemeMode> = context.cartridgeDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        ThemeMode.entries.find { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val useAmoledBlack: Flow<Boolean> = context.cartridgeDataStore.data.map { prefs ->
        prefs[Keys.USE_AMOLED_BLACK] ?: true
    }

    val gridColumns: Flow<Int> = context.cartridgeDataStore.data.map { prefs ->
        prefs[Keys.GRID_COLUMNS] ?: 3
    }

    val cardLayoutStyle: Flow<CardLayoutStyle> = context.cartridgeDataStore.data.map { prefs ->
        val raw = prefs[Keys.CARD_LAYOUT_STYLE]
        CardLayoutStyle.entries.find { it.name == raw } ?: CardLayoutStyle.SQUARE
    }

    suspend fun setCardLayoutStyle(style: CardLayoutStyle) {
        context.cartridgeDataStore.edit { prefs ->
            prefs[Keys.CARD_LAYOUT_STYLE] = style.name
        }
    }

    val restoreProfileOnScreenOff: Flow<Boolean> = context.cartridgeDataStore.data.map { prefs ->
        prefs[Keys.RESTORE_PROFILE_ON_SCREEN_OFF] ?: false
    }

    suspend fun getRestoreProfileOnScreenOff(): Boolean =
        restoreProfileOnScreenOff.first()

    suspend fun setRestoreProfileOnScreenOff(enabled: Boolean) {
        context.cartridgeDataStore.edit { prefs ->
            prefs[Keys.RESTORE_PROFILE_ON_SCREEN_OFF] = enabled
        }
    }

    override val defaultLaunchProfile: Flow<DefaultLaunchProfile> =
        context.cartridgeDataStore.data.map { prefs ->
            DefaultLaunchProfile(
                autoDndEnabled = prefs[Keys.DEFAULT_AUTO_DND_ENABLED] ?: false,
                mediaVolumeLevel = prefs[Keys.DEFAULT_MEDIA_VOLUME],
                brightnessLevel = prefs[Keys.DEFAULT_BRIGHTNESS],
                skipVolumeOnHeadphones = prefs[Keys.SKIP_VOLUME_ON_HEADPHONES] ?: true
            )
        }

    override suspend fun getDefaultLaunchProfile(): DefaultLaunchProfile =
        defaultLaunchProfile.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.cartridgeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setUseAmoledBlack(enabled: Boolean) {
        context.cartridgeDataStore.edit { prefs ->
            prefs[Keys.USE_AMOLED_BLACK] = enabled
        }
    }

    suspend fun setGridColumns(columns: Int) {
        context.cartridgeDataStore.edit { prefs ->
            prefs[Keys.GRID_COLUMNS] = columns.coerceIn(3, 4)
        }
    }

    suspend fun setDefaultAutoDndEnabled(enabled: Boolean) {
        context.cartridgeDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_AUTO_DND_ENABLED] = enabled
        }
    }

    suspend fun setDefaultMediaVolume(level: Int?) {
        context.cartridgeDataStore.edit { prefs ->
            if (level != null) {
                prefs[Keys.DEFAULT_MEDIA_VOLUME] = level
            } else {
                prefs.remove(Keys.DEFAULT_MEDIA_VOLUME)
            }
        }
    }

    suspend fun setDefaultBrightness(level: Int?) {
        context.cartridgeDataStore.edit { prefs ->
            if (level != null) {
                prefs[Keys.DEFAULT_BRIGHTNESS] = level.coerceIn(0, 255)
            } else {
                prefs.remove(Keys.DEFAULT_BRIGHTNESS)
            }
        }
    }

    suspend fun setSkipVolumeOnHeadphones(skip: Boolean) {
        context.cartridgeDataStore.edit { prefs ->
            prefs[Keys.SKIP_VOLUME_ON_HEADPHONES] = skip
        }
    }

    suspend fun setDefaultLaunchProfile(profile: DefaultLaunchProfile) {
        context.cartridgeDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_AUTO_DND_ENABLED] = profile.autoDndEnabled
            if (profile.mediaVolumeLevel != null) {
                prefs[Keys.DEFAULT_MEDIA_VOLUME] = profile.mediaVolumeLevel
            } else {
                prefs.remove(Keys.DEFAULT_MEDIA_VOLUME)
            }
            if (profile.brightnessLevel != null) {
                prefs[Keys.DEFAULT_BRIGHTNESS] = profile.brightnessLevel.coerceIn(0, 255)
            } else {
                prefs.remove(Keys.DEFAULT_BRIGHTNESS)
            }
            prefs[Keys.SKIP_VOLUME_ON_HEADPHONES] = profile.skipVolumeOnHeadphones
        }
    }

    override suspend fun savePreLaunchState(state: PreLaunchState) {
        context.cartridgeDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_GAME_PACKAGE] = state.activeGamePackage
            if (state.originalInterruptionFilter != null) {
                prefs[Keys.ORIGINAL_INTERRUPTION_FILTER] = state.originalInterruptionFilter
            } else {
                prefs.remove(Keys.ORIGINAL_INTERRUPTION_FILTER)
            }
            if (state.originalMediaVolume != null) {
                prefs[Keys.ORIGINAL_MEDIA_VOLUME] = state.originalMediaVolume
            } else {
                prefs.remove(Keys.ORIGINAL_MEDIA_VOLUME)
            }
            if (state.originalBrightnessMode != null) {
                prefs[Keys.ORIGINAL_BRIGHTNESS_MODE] = state.originalBrightnessMode
            } else {
                prefs.remove(Keys.ORIGINAL_BRIGHTNESS_MODE)
            }
            if (state.originalBrightness != null) {
                prefs[Keys.ORIGINAL_BRIGHTNESS] = state.originalBrightness
            } else {
                prefs.remove(Keys.ORIGINAL_BRIGHTNESS)
            }
            prefs[Keys.CAPTURED_AT] = state.capturedAt
        }
    }

    override suspend fun getPreLaunchState(): PreLaunchState? {
        val prefs = context.cartridgeDataStore.data.first()
        val pkg = prefs[Keys.ACTIVE_GAME_PACKAGE] ?: return null
        return PreLaunchState(
            activeGamePackage = pkg,
            originalInterruptionFilter = prefs[Keys.ORIGINAL_INTERRUPTION_FILTER],
            originalMediaVolume = prefs[Keys.ORIGINAL_MEDIA_VOLUME],
            originalBrightnessMode = prefs[Keys.ORIGINAL_BRIGHTNESS_MODE],
            originalBrightness = prefs[Keys.ORIGINAL_BRIGHTNESS],
            capturedAt = prefs[Keys.CAPTURED_AT] ?: 0L
        )
    }

    override suspend fun clearPreLaunchState() {
        context.cartridgeDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_GAME_PACKAGE)
            prefs.remove(Keys.ORIGINAL_INTERRUPTION_FILTER)
            prefs.remove(Keys.ORIGINAL_MEDIA_VOLUME)
            prefs.remove(Keys.ORIGINAL_BRIGHTNESS_MODE)
            prefs.remove(Keys.ORIGINAL_BRIGHTNESS)
            prefs.remove(Keys.CAPTURED_AT)
        }
    }
}
