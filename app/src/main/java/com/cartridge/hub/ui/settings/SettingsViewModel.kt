package com.cartridge.hub.ui.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartridge.hub.data.local.CardLayoutStyle
import com.cartridge.hub.data.local.PreferencesManager
import com.cartridge.hub.data.local.ThemeMode
import com.cartridge.hub.domain.model.DefaultLaunchProfile
import com.cartridge.hub.domain.repository.CollectionRepository
import com.cartridge.hub.domain.repository.GameRepository
import com.cartridge.hub.domain.repository.PlaytimeRepository
import com.cartridge.hub.domain.repository.ProfileRepository
import com.cartridge.hub.domain.service.ProfileNotificationManager
import com.cartridge.hub.domain.service.SystemSettingsController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

@Immutable
data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useAmoledBlack: Boolean = true,
    val gridColumns: Int = 3,
    val cardLayoutStyle: CardLayoutStyle = CardLayoutStyle.SQUARE,
    val defaultProfile: DefaultLaunchProfile = DefaultLaunchProfile(),
    val restoreProfileOnScreenOff: Boolean = false,
    val maxMediaVolume: Int = 15,
    val hasUsageStatsPermission: Boolean = false,
    val hasDndPermission: Boolean = false,
    val hasWriteSettingsPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val statusMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager,
    private val gameRepository: GameRepository,
    private val profileRepository: ProfileRepository,
    private val collectionRepository: CollectionRepository,
    private val playtimeRepository: PlaytimeRepository,
    private val systemSettingsController: SystemSettingsController,
    private val profileNotificationManager: ProfileNotificationManager
) : ViewModel() {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val permissionTick = MutableStateFlow(0)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesManager.themeMode,
        preferencesManager.useAmoledBlack,
        preferencesManager.gridColumns,
        preferencesManager.cardLayoutStyle,
        preferencesManager.defaultLaunchProfile,
        preferencesManager.restoreProfileOnScreenOff,
        permissionTick,
        statusMessage
    ) { values ->
        val mode = values[0] as ThemeMode
        val amoled = values[1] as Boolean
        val cols = values[2] as Int
        val layoutStyle = values[3] as CardLayoutStyle
        val defaultProf = values[4] as DefaultLaunchProfile
        val restoreOnScreenOff = values[5] as Boolean
        val msg = values[7] as String?

        SettingsUiState(
            themeMode = mode,
            useAmoledBlack = amoled,
            gridColumns = cols,
            cardLayoutStyle = layoutStyle,
            defaultProfile = defaultProf,
            restoreProfileOnScreenOff = restoreOnScreenOff,
            maxMediaVolume = systemSettingsController.getMaxMediaVolume(),
            hasUsageStatsPermission = playtimeRepository.hasUsageStatsPermission(),
            hasDndPermission = systemSettingsController.hasDndPermission(),
            hasWriteSettingsPermission = systemSettingsController.hasWriteSettingsPermission(),
            hasNotificationPermission = profileNotificationManager.hasNotificationPermission(),
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun refreshPermissions() {
        permissionTick.value += 1
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesManager.setThemeMode(mode)
        }
    }

    fun setUseAmoledBlack(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setUseAmoledBlack(enabled)
        }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch {
            preferencesManager.setGridColumns(columns)
        }
    }

    fun setCardLayoutStyle(style: CardLayoutStyle) {
        viewModelScope.launch {
            preferencesManager.setCardLayoutStyle(style)
        }
    }

    fun setDefaultAutoDnd(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDefaultAutoDndEnabled(enabled)
        }
    }

    fun setDefaultMediaVolume(level: Int?) {
        viewModelScope.launch {
            preferencesManager.setDefaultMediaVolume(level)
        }
    }

    fun setDefaultBrightness(level: Int?) {
        viewModelScope.launch {
            preferencesManager.setDefaultBrightness(level)
        }
    }

    fun setSkipVolumeOnHeadphones(skip: Boolean) {
        viewModelScope.launch {
            preferencesManager.setSkipVolumeOnHeadphones(skip)
        }
    }

    fun setRestoreProfileOnScreenOff(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setRestoreProfileOnScreenOff(enabled)
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val games = gameRepository.observeAllGames().first()
                    val profiles = profileRepository.observeAllProfiles().first()
                    val collections = collectionRepository.observeCollections().first()

                    val collectionBackups = collections.map { col ->
                        val pkgs = collectionRepository.observePackageNamesInCollection(col.id).first()
                        CollectionBackup(name = col.name, packageNames = pkgs)
                    }

                    val overrides = games
                        .filter {
                            it.customTitle != null || it.isFavorite || it.isHidden || it.isManuallyAdded
                        }
                        .map {
                            GameOverrideBackup(
                                packageName = it.packageName,
                                customTitle = it.customTitle,
                                isFavorite = it.isFavorite,
                                isHidden = it.isHidden,
                                isManuallyAdded = it.isManuallyAdded
                            )
                        }

                    val defaultProf = preferencesManager.getDefaultLaunchProfile()

                    val payload = BackupPayload(
                        defaultProfile = defaultProf,
                        gameOverrides = overrides,
                        profiles = profiles,
                        collections = collectionBackups
                    )
                    val encoded = json.encodeToString(payload)
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(encoded.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output stream")
                }
            }
            statusMessage.value = if (result.isSuccess) {
                "Backup exported successfully"
            } else {
                "Export failed: ${result.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    } ?: error("Unable to open backup file")

                    val payload = json.decodeFromString<BackupPayload>(raw)
                    payload.defaultProfile?.let { restoredDefault ->
                        preferencesManager.setDefaultLaunchProfile(restoredDefault)
                    }
                    val installedPackages = gameRepository.observeAllGames().first()
                        .map { it.packageName }
                        .toSet()

                    for (override in payload.gameOverrides) {
                        if (override.packageName in installedPackages) {
                            gameRepository.updateCustomTitle(override.packageName, override.customTitle)
                            gameRepository.setFavorite(override.packageName, override.isFavorite)
                            gameRepository.setHidden(override.packageName, override.isHidden)
                            gameRepository.setManuallyAdded(override.packageName, override.isManuallyAdded)
                        }
                    }

                    for (profile in payload.profiles) {
                        if (profile.packageName in installedPackages) {
                            profileRepository.upsertProfile(profile)
                        }
                    }

                    val existingCollections = collectionRepository.observeCollections().first()
                        .associateBy { it.name.lowercase() }

                    for (col in payload.collections) {
                        val existing = existingCollections[col.name.lowercase()]
                        val collectionId = existing?.id ?: collectionRepository.createCollection(col.name)
                        if (collectionId > 0L) {
                            for (pkg in col.packageNames) {
                                if (pkg in installedPackages) {
                                    collectionRepository.addGameToCollection(pkg, collectionId)
                                }
                            }
                        }
                    }
                }
            }
            statusMessage.value = if (result.isSuccess) {
                "Backup imported successfully"
            } else {
                "Import failed: ${result.exceptionOrNull()?.localizedMessage ?: "Invalid file"}"
            }
        }
    }
}
