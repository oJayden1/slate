package com.cartridge.hub.data.service

import com.cartridge.hub.domain.model.DefaultLaunchProfile
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.model.GameProfile
import com.cartridge.hub.domain.model.PreLaunchState
import com.cartridge.hub.domain.repository.GameRepository
import com.cartridge.hub.domain.service.DefaultProfileStore
import com.cartridge.hub.domain.service.PreLaunchStateStore
import com.cartridge.hub.domain.service.ProfileNotificationManager
import com.cartridge.hub.domain.service.SystemSettingsController
import com.cartridge.hub.ui.settings.BackupPayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProfileOrchestratorTest {

    private lateinit var fakeController: FakeSystemSettingsController
    private lateinit var fakeStore: FakePreLaunchStateStore
    private lateinit var fakeDefaultStore: FakeDefaultProfileStore
    private lateinit var fakeGameRepo: FakeGameRepository
    private lateinit var fakeNotificationManager: FakeProfileNotificationManager
    private lateinit var orchestrator: ProfileOrchestratorImpl

    @Before
    fun setup() {
        fakeController = FakeSystemSettingsController(
            currentVolume = 8,
            maxVolume = 15,
            headphonesActive = false,
            dndGranted = true,
            currentFilter = 1, // INTERRUPTION_FILTER_ALL
            writeSettingsGranted = true,
            currentBrightnessMode = 1, // AUTOMATIC
            currentBrightness = 120
        )
        fakeStore = FakePreLaunchStateStore()
        fakeDefaultStore = FakeDefaultProfileStore()
        fakeGameRepo = FakeGameRepository()
        fakeNotificationManager = FakeProfileNotificationManager()
        orchestrator = ProfileOrchestratorImpl(
            fakeController,
            fakeStore,
            fakeDefaultStore,
            fakeGameRepo,
            fakeNotificationManager
        )
    }

    @Test
    fun `applyProfileForLaunch captures original state and applies overrides`() = runTest {
        val profile = GameProfile(
            packageName = "com.example.game",
            autoDndEnabled = true,
            mediaVolumeLevel = 0,
            brightnessLevel = 220
        )

        orchestrator.applyProfileForLaunch("com.example.game", profile)

        assertEquals(0, fakeController.currentVolume)
        assertTrue(fakeController.isDndActive)
        assertEquals(220, fakeController.currentBrightness)
        assertEquals(0, fakeController.currentBrightnessMode) // MANUAL

        val saved = fakeStore.getPreLaunchState()
        assertEquals("com.example.game", saved?.activeGamePackage)
        assertEquals(8, saved?.originalMediaVolume)
        assertEquals(1, saved?.originalInterruptionFilter)
        assertEquals(1, saved?.originalBrightnessMode)
        assertEquals(120, saved?.originalBrightness)
    }

    @Test
    fun `restoreIfNeeded restores original state and clears store`() = runTest {
        val profile = GameProfile(
            packageName = "com.example.game",
            autoDndEnabled = true,
            mediaVolumeLevel = 3,
            brightnessLevel = 200
        )
        orchestrator.applyProfileForLaunch("com.example.game", profile)

        val restored = orchestrator.restoreIfNeeded()

        assertTrue(restored)
        assertEquals(8, fakeController.currentVolume)
        assertEquals(1, fakeController.currentFilter)
        assertEquals(1, fakeController.currentBrightnessMode)
        assertEquals(120, fakeController.currentBrightness)
        assertNull(fakeStore.getPreLaunchState())
        assertFalse(orchestrator.hasPendingRestore())
    }

    @Test
    fun `restoreIfNeeded returns false when no pre-launch state exists`() = runTest {
        assertFalse(orchestrator.restoreIfNeeded())
    }

    @Test
    fun `consecutive launches preserve original pre-launch values`() = runTest {
        orchestrator.applyProfileForLaunch(
            "com.example.game1",
            GameProfile("com.example.game1", autoDndEnabled = true, mediaVolumeLevel = 2)
        )
        orchestrator.applyProfileForLaunch(
            "com.example.game2",
            GameProfile("com.example.game2", autoDndEnabled = false, mediaVolumeLevel = 12)
        )

        assertEquals(12, fakeController.currentVolume)
        val saved = fakeStore.getPreLaunchState()
        assertEquals("com.example.game2", saved?.activeGamePackage)
        assertEquals(8, saved?.originalMediaVolume)

        orchestrator.restoreIfNeeded()
        assertEquals(8, fakeController.currentVolume)
        assertEquals(1, fakeController.currentFilter)
    }

    @Test
    fun `revoked permissions mid-session still restore volume and clear state`() = runTest {
        orchestrator.applyProfileForLaunch(
            "com.example.game",
            GameProfile("com.example.game", autoDndEnabled = true, mediaVolumeLevel = 0, brightnessLevel = 240)
        )

        // Simulate user revoking permissions while game is running
        fakeController.dndGranted = false
        fakeController.writeSettingsGranted = false

        val restored = orchestrator.restoreIfNeeded()

        assertTrue(restored)
        assertEquals(8, fakeController.currentVolume)
        assertNull(fakeStore.getPreLaunchState())
    }

    @Test
    fun `resolveEffectiveProfile falls back to global default for null fields`() {
        val defaultProfile = DefaultLaunchProfile(
            autoDndEnabled = true,
            mediaVolumeLevel = 4,
            brightnessLevel = 190,
            skipVolumeOnHeadphones = true
        )

        // Null game profile uses all global defaults
        val allDefaults = ProfileOrchestratorImpl.resolveEffectiveProfile(null, defaultProfile)
        assertTrue(allDefaults.autoDndEnabled)
        assertEquals(4, allDefaults.mediaVolumeLevel)
        assertEquals(190, allDefaults.brightnessLevel)

        // Partial override: explicitly disable DND and override volume, keep global brightness
        val partial = GameProfile(
            packageName = "com.example.game",
            autoDndOverride = false,
            mediaVolumeLevel = 11,
            brightnessLevel = null
        )
        val resolvedPartial = ProfileOrchestratorImpl.resolveEffectiveProfile(partial, defaultProfile)
        assertFalse(resolvedPartial.autoDndEnabled)
        assertEquals(11, resolvedPartial.mediaVolumeLevel)
        assertEquals(190, resolvedPartial.brightnessLevel)
    }

    @Test
    fun `applyProfileForLaunch uses global defaults when game has no profile`() = runTest {
        fakeDefaultStore.state.value = DefaultLaunchProfile(
            autoDndEnabled = true,
            mediaVolumeLevel = 2,
            brightnessLevel = 210,
            skipVolumeOnHeadphones = true
        )

        orchestrator.applyProfileForLaunch("com.example.game", null)

        assertTrue(fakeController.isDndActive)
        assertEquals(2, fakeController.currentVolume)
        assertEquals(210, fakeController.currentBrightness)
    }

    @Test
    fun `headphone protection skips volume override and does not overwrite volume on restore`() = runTest {
        fakeController.headphonesActive = true
        fakeDefaultStore.state.value = DefaultLaunchProfile(
            autoDndEnabled = true,
            mediaVolumeLevel = 0,
            skipVolumeOnHeadphones = true
        )

        orchestrator.applyProfileForLaunch("com.example.game", null)

        // DND still applied, but volume remained untouched at 8
        assertTrue(fakeController.isDndActive)
        assertEquals(8, fakeController.currentVolume)
        assertNull(fakeStore.getPreLaunchState()?.originalMediaVolume)

        // User adjusts headphone volume during gameplay
        fakeController.currentVolume = 11

        orchestrator.restoreIfNeeded()
        // Volume should NOT be overwritten back to 8
        assertEquals(11, fakeController.currentVolume)
        assertEquals(1, fakeController.currentFilter)
    }

    @Test
    fun `headphone volume is overridden when skipVolumeOnHeadphones is false`() = runTest {
        fakeController.headphonesActive = true
        fakeDefaultStore.state.value = DefaultLaunchProfile(
            autoDndEnabled = false,
            mediaVolumeLevel = 3,
            skipVolumeOnHeadphones = false
        )

        orchestrator.applyProfileForLaunch("com.example.game", null)
        assertEquals(3, fakeController.currentVolume)

        orchestrator.restoreIfNeeded()
        assertEquals(8, fakeController.currentVolume)
    }

    @Test
    fun `legacy backup json without defaultProfile deserializes cleanly`() {
        val legacyJson = """
            {
              "version": 1,
              "exportedAt": 1700000000000,
              "gameOverrides": [],
              "profiles": [
                {
                  "packageName": "com.example.game",
                  "autoDndEnabled": true,
                  "mediaVolumeLevel": 5,
                  "brightnessLevel": null
                }
              ],
              "collections": []
            }
        """.trimIndent()

        val json = Json { ignoreUnknownKeys = true }
        val payload = json.decodeFromString<BackupPayload>(legacyJson)

        assertNull(payload.defaultProfile)
        assertEquals(1, payload.profiles.size)
        assertTrue(payload.profiles.first().autoDndEnabled)
        assertNull(payload.profiles.first().autoDndOverride)
    }

    @Test
    fun `active profile notification is shown on launch and dismissed on restore`() = runTest {
        fakeGameRepo.games["com.example.game"] = Game(
            packageName = "com.example.game",
            title = "Example Game",
            customTitle = "Retro Quest"
        )
        orchestrator.applyProfileForLaunch(
            "com.example.game",
            GameProfile("com.example.game", autoDndOverride = true)
        )

        assertEquals("Retro Quest", fakeNotificationManager.activeTitle)

        orchestrator.restoreIfNeeded()
        assertNull(fakeNotificationManager.activeTitle)
    }

    private class FakeProfileNotificationManager : ProfileNotificationManager {
        var activeTitle: String? = null
        override fun hasNotificationPermission(): Boolean = true
        override fun showActiveProfileNotification(gameTitle: String) {
            activeTitle = gameTitle
        }
        override fun dismissActiveProfileNotification() {
            activeTitle = null
        }
    }

    private class FakeGameRepository : GameRepository {
        val games = mutableMapOf<String, Game>()
        override fun observeVisibleGames(): Flow<List<Game>> = flowOf(games.values.toList())
        override fun observeAllGames(): Flow<List<Game>> = flowOf(games.values.toList())
        override fun observeRecentlyPlayedGames(limit: Int): Flow<List<Game>> = flowOf(emptyList())
        override suspend fun getTopWidgetGames(limit: Int): List<Game> = emptyList()
        override suspend fun getGame(packageName: String): Game? = games[packageName]
        override suspend fun upsertGames(games: List<Game>) {}
        override suspend fun upsertGame(game: Game) { this.games[game.packageName] = game }
        override suspend fun deleteByPackageName(packageName: String) { games.remove(packageName) }
        override suspend fun setFavorite(packageName: String, isFavorite: Boolean) {}
        override suspend fun setHidden(packageName: String, isHidden: Boolean) {}
        override suspend fun setManuallyAdded(packageName: String, isManuallyAdded: Boolean) {}
        override suspend fun updateCustomTitle(packageName: String, customTitle: String?) {}
        override suspend fun updateCustomCoverPath(packageName: String, customCoverPath: String?) {}
        override suspend fun updatePlaytimeStats(packageName: String, totalPlaytimeMs: Long, lastPlayedAt: Long?) {}
        override suspend fun updatePlaytimeStatsBatch(updates: List<com.cartridge.hub.domain.model.PlaytimeStatsUpdate>) {}
    }

    private class FakeDefaultProfileStore : DefaultProfileStore {
        val state = MutableStateFlow(DefaultLaunchProfile())
        override val defaultLaunchProfile: Flow<DefaultLaunchProfile> = state
        override suspend fun getDefaultLaunchProfile(): DefaultLaunchProfile = state.value
    }

    private class FakePreLaunchStateStore : PreLaunchStateStore {
        private var state: PreLaunchState? = null
        override suspend fun savePreLaunchState(state: PreLaunchState) {
            this.state = state
        }
        override suspend fun getPreLaunchState(): PreLaunchState? = state
        override suspend fun clearPreLaunchState() {
            this.state = null
        }
    }

    private class FakeSystemSettingsController(
        var currentVolume: Int,
        val maxVolume: Int,
        var headphonesActive: Boolean,
        var dndGranted: Boolean,
        var currentFilter: Int,
        var writeSettingsGranted: Boolean,
        var currentBrightnessMode: Int,
        var currentBrightness: Int
    ) : SystemSettingsController {
        var isDndActive: Boolean = false

        override fun getMaxMediaVolume(): Int = maxVolume
        override fun getCurrentMediaVolume(): Int = currentVolume
        override fun setMediaVolume(level: Int) {
            currentVolume = level.coerceIn(0, maxVolume)
        }
        override fun isHeadphoneOutputActive(): Boolean = headphonesActive

        override fun hasDndPermission(): Boolean = dndGranted
        override fun getCurrentInterruptionFilter(): Int? = if (dndGranted) currentFilter else null
        override fun setDndEnabled(enabled: Boolean) {
            if (dndGranted) {
                isDndActive = enabled
                currentFilter = if (enabled) 2 else 1
            }
        }
        override fun setInterruptionFilter(filter: Int) {
            if (dndGranted) {
                currentFilter = filter
                isDndActive = filter != 1
            }
        }

        override fun hasWriteSettingsPermission(): Boolean = writeSettingsGranted
        override fun getCurrentBrightnessMode(): Int? =
            if (writeSettingsGranted) currentBrightnessMode else null
        override fun getCurrentBrightness(): Int? =
            if (writeSettingsGranted) currentBrightness else null
        override fun setBrightness(mode: Int, brightness: Int) {
            if (writeSettingsGranted) {
                currentBrightnessMode = mode
                currentBrightness = brightness.coerceIn(0, 255)
            }
        }
    }
}
