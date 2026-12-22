package com.cartridge.hub.ui.library

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartridge.hub.data.local.CardLayoutStyle
import com.cartridge.hub.data.local.PreferencesManager
import com.cartridge.hub.data.service.CoverArtManager
import com.cartridge.hub.data.service.GameDiscoveryManager
import com.cartridge.hub.data.service.GameLauncher
import com.cartridge.hub.domain.model.DefaultLaunchProfile
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.model.GameCollection
import com.cartridge.hub.domain.model.GameProfile
import com.cartridge.hub.domain.model.GameSortOrder
import com.cartridge.hub.domain.repository.CollectionRepository
import com.cartridge.hub.domain.repository.GameRepository
import com.cartridge.hub.domain.repository.PlaytimeRepository
import com.cartridge.hub.domain.repository.ProfileRepository
import com.cartridge.hub.domain.service.SystemSettingsController
import com.cartridge.hub.domain.usecase.FilterAndSortGamesUseCase
import com.cartridge.hub.ui.widget.SlateGlanceWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class LibraryUiState(
    val games: List<Game> = emptyList(),
    val recentlyPlayed: List<Game> = emptyList(),
    val allInstalledApps: List<Game> = emptyList(),
    val collections: List<GameCollection> = emptyList(),
    val profilesByPackage: Map<String, GameProfile> = emptyMap(),
    val defaultProfile: DefaultLaunchProfile = DefaultLaunchProfile(),
    val searchQuery: String = "",
    val favoritesOnly: Boolean = false,
    val selectedCollectionId: Long? = null,
    val sortOrder: GameSortOrder = GameSortOrder.RECENTLY_PLAYED,
    val gridColumns: Int = 3,
    val cardLayoutStyle: CardLayoutStyle = CardLayoutStyle.SQUARE,
    val hasUsageStatsPermission: Boolean = true,
    val hasDndPermission: Boolean = true,
    val hasWriteSettingsPermission: Boolean = false,
    val maxMediaVolume: Int = 15
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LibraryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameRepository: GameRepository,
    private val profileRepository: ProfileRepository,
    private val collectionRepository: CollectionRepository,
    private val playtimeRepository: PlaytimeRepository,
    private val gameDiscoveryManager: GameDiscoveryManager,
    private val coverArtManager: CoverArtManager,
    private val gameLauncher: GameLauncher,
    private val systemSettingsController: SystemSettingsController,
    private val preferencesManager: PreferencesManager,
    private val filterAndSortGames: FilterAndSortGamesUseCase
) : ViewModel() {

    private data class PermissionSnapshot(
        val hasUsageStatsPermission: Boolean,
        val hasDndPermission: Boolean,
        val hasWriteSettingsPermission: Boolean,
        val maxMediaVolume: Int
    )

    private val searchQuery = MutableStateFlow("")
    private val favoritesOnly = MutableStateFlow(false)
    private val selectedCollectionId = MutableStateFlow<Long?>(null)
    private val sortOrder = MutableStateFlow(GameSortOrder.RECENTLY_PLAYED)
    private val permissionSnapshot = MutableStateFlow(readPermissions())

    private val selectedCollectionPackages = selectedCollectionId.flatMapLatest { collectionId ->
        if (collectionId == null) {
            flowOf<Set<String>?>(null)
        } else {
            collectionRepository.observePackageNamesInCollection(collectionId)
                .map { it.toSet() }
                .distinctUntilChanged()
        }
    }

    private val profilesByPackageFlow = profileRepository.observeAllProfiles()
        .map { profiles -> profiles.associateBy { it.packageName } }
        .distinctUntilChanged()

    private data class FilterParams(
        val query: String,
        val favoritesOnly: Boolean,
        val collectionId: Long?,
        val collectionPackages: Set<String>?,
        val sortOrder: GameSortOrder
    )

    private val filterParamsFlow = combine(
        searchQuery,
        favoritesOnly,
        selectedCollectionId,
        selectedCollectionPackages,
        sortOrder
    ) { query, favOnly, colId, colPkgs, sort ->
        FilterParams(query, favOnly, colId, colPkgs, sort)
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        gameRepository.observeVisibleGames(),
        gameRepository.observeRecentlyPlayedGames(3),
        gameRepository.observeAllGames(),
        collectionRepository.observeCollections(),
        profilesByPackageFlow,
        filterParamsFlow,
        preferencesManager.gridColumns,
        preferencesManager.cardLayoutStyle,
        preferencesManager.defaultLaunchProfile,
        permissionSnapshot
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val visibleGames = values[0] as List<Game>
        @Suppress("UNCHECKED_CAST")
        val recentGames = values[1] as List<Game>
        @Suppress("UNCHECKED_CAST")
        val allApps = values[2] as List<Game>
        @Suppress("UNCHECKED_CAST")
        val collections = values[3] as List<GameCollection>
        @Suppress("UNCHECKED_CAST")
        val profilesByPkg = values[4] as Map<String, GameProfile>
        val filters = values[5] as FilterParams
        val gridCols = values[6] as Int
        val layoutStyle = values[7] as CardLayoutStyle
        val defaultProf = values[8] as DefaultLaunchProfile
        val permissions = values[9] as PermissionSnapshot

        val filtered = filterAndSortGames(
            games = visibleGames,
            searchQuery = filters.query,
            favoritesOnly = filters.favoritesOnly,
            collectionPackageNames = filters.collectionPackages,
            sortOrder = filters.sortOrder
        )

        LibraryUiState(
            games = filtered,
            recentlyPlayed = recentGames,
            allInstalledApps = allApps,
            collections = collections,
            profilesByPackage = profilesByPkg,
            defaultProfile = defaultProf,
            searchQuery = filters.query,
            favoritesOnly = filters.favoritesOnly,
            selectedCollectionId = filters.collectionId,
            sortOrder = filters.sortOrder,
            gridColumns = gridCols,
            cardLayoutStyle = layoutStyle,
            hasUsageStatsPermission = permissions.hasUsageStatsPermission,
            hasDndPermission = permissions.hasDndPermission,
            hasWriteSettingsPermission = permissions.hasWriteSettingsPermission,
            maxMediaVolume = permissions.maxMediaVolume
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    init {
        refreshLibrary()
    }

    private fun readPermissions(): PermissionSnapshot = PermissionSnapshot(
        hasUsageStatsPermission = playtimeRepository.hasUsageStatsPermission(),
        hasDndPermission = systemSettingsController.hasDndPermission(),
        hasWriteSettingsPermission = systemSettingsController.hasWriteSettingsPermission(),
        maxMediaVolume = systemSettingsController.getMaxMediaVolume()
    )

    fun refreshLibrary() {
        permissionSnapshot.value = readPermissions()
        viewModelScope.launch {
            gameDiscoveryManager.syncInstalledApps()
            if (permissionSnapshot.value.hasUsageStatsPermission) {
                val visiblePackages = gameRepository.observeVisibleGames().first()
                    .map { it.packageName }
                    .toSet()
                playtimeRepository.syncLibraryPlaytime(visiblePackages)
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onToggleFavoritesOnly() {
        favoritesOnly.value = !favoritesOnly.value
    }

    fun onSelectCollection(collectionId: Long?) {
        selectedCollectionId.value = if (selectedCollectionId.value == collectionId) null else collectionId
    }

    fun onSortOrderChange(order: GameSortOrder) {
        sortOrder.value = order
    }

    fun launchGame(packageName: String) {
        viewModelScope.launch {
            gameLauncher.launchGame(packageName)
        }
    }

    fun setFavorite(packageName: String, isFavorite: Boolean) {
        viewModelScope.launch {
            gameRepository.setFavorite(packageName, isFavorite)
            SlateGlanceWidget.refreshAll(context)
        }
    }

    fun setHidden(packageName: String, isHidden: Boolean) {
        viewModelScope.launch {
            gameRepository.setHidden(packageName, isHidden)
        }
    }

    fun setAppIncluded(game: Game, include: Boolean) {
        viewModelScope.launch {
            if (include) {
                gameRepository.setHidden(game.packageName, false)
                if (!game.isDetectedGame) {
                    gameRepository.setManuallyAdded(game.packageName, true)
                }
            } else {
                if (game.isDetectedGame) {
                    gameRepository.setHidden(game.packageName, true)
                } else {
                    gameRepository.setManuallyAdded(game.packageName, false)
                }
            }
        }
    }

    fun updateCustomTitle(packageName: String, customTitle: String?) {
        viewModelScope.launch {
            gameRepository.updateCustomTitle(
                packageName,
                customTitle?.trim()?.takeIf { it.isNotEmpty() }
            )
        }
    }

    fun setCustomCover(packageName: String, uri: Uri) {
        viewModelScope.launch {
            coverArtManager.saveCustomCover(packageName, uri)
        }
    }

    fun resetCustomCover(packageName: String) {
        viewModelScope.launch {
            coverArtManager.resetCustomCover(packageName)
        }
    }

    fun saveProfile(profile: GameProfile) {
        viewModelScope.launch {
            val hasAny = profile.autoDndOverride != null ||
                profile.autoDndEnabled ||
                profile.mediaVolumeLevel != null ||
                profile.brightnessLevel != null
            if (hasAny) {
                profileRepository.upsertProfile(profile)
            } else {
                profileRepository.deleteProfile(profile.packageName)
            }
        }
    }

    fun createCollection(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            collectionRepository.createCollection(trimmed)
        }
    }

    fun observeCollectionIdsForGame(packageName: String) =
        collectionRepository.observeCollectionIdsForGame(packageName)

    fun toggleGameInCollection(packageName: String, collectionId: Long, currentlyIn: Boolean) {
        viewModelScope.launch {
            if (currentlyIn) {
                collectionRepository.removeGameFromCollection(packageName, collectionId)
            } else {
                collectionRepository.addGameToCollection(packageName, collectionId)
            }
        }
    }
}
