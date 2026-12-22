package com.cartridge.hub.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cartridge.hub.data.local.CardLayoutStyle
import com.cartridge.hub.domain.model.DefaultLaunchProfile
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.model.GameProfile
import com.cartridge.hub.domain.model.GameSortOrder
import com.cartridge.hub.ui.components.AppIconImage
import com.cartridge.hub.ui.components.OnResumeEffect
import com.cartridge.hub.ui.components.formatLastPlayed
import com.cartridge.hub.ui.components.gamepadFocusRing
import com.cartridge.hub.ui.components.hazeSourceIfAvailable
import com.cartridge.hub.ui.components.openDndPolicySettings
import com.cartridge.hub.ui.components.openUsageAccessSettings
import com.cartridge.hub.ui.navigation.FloatingBarScrollState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel = hiltViewModel(),
    floatingBarScrollState: FloatingBarScrollState? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    OnResumeEffect {
        viewModel.refreshLibrary()
    }

    var showSearchBar by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showAddManageApps by remember { mutableStateOf(false) }
    var showNewCollectionDialog by remember { mutableStateOf(false) }
    var selectedGameForDetail by remember { mutableStateOf<Game?>(null) }

    LaunchedEffect(gridState.canScrollForward, gridState.canScrollBackward) {
        if (!gridState.canScrollForward && !gridState.canScrollBackward) {
            scrollBehavior.state.heightOffset = 0f
            floatingBarScrollState?.show()
        }
    }

    LaunchedEffect(showSearchBar) {
        scrollBehavior.state.heightOffset = 0f
        floatingBarScrollState?.show()
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val extraSearchPadding = if (showSearchBar) 68.dp else 0.dp
    val bgColor = MaterialTheme.colorScheme.background

    val containerModifier = Modifier
        .fillMaxSize()
        .nestedScroll(scrollBehavior.nestedScrollConnection)
        .let { mod ->
            if (floatingBarScrollState != null) {
                mod.nestedScroll(floatingBarScrollState.nestedScrollConnection)
            } else {
                mod
            }
        }

    val isAnyOverlayOpen = showSortMenu || showAddManageApps || selectedGameForDetail != null

    Box(modifier = containerModifier) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(uiState.gridColumns),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = statusBarTop + 68.dp + extraSearchPadding,
                end = 16.dp,
                bottom = 120.dp + navBarBottom
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .hazeSourceIfAvailable()
                .focusProperties { canFocus = !isAnyOverlayOpen }
        ) {
            // Permission Banner (non-intrusive)
            if (!uiState.hasUsageStatsPermission || !uiState.hasDndPermission) {
                item(
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "permission_banner"
                ) {
                    PermissionBannerCard(
                        needsUsageStats = !uiState.hasUsageStatsPermission,
                        needsDnd = !uiState.hasDndPermission,
                        onGrantUsage = { context.openUsageAccessSettings() },
                        onGrantDnd = { context.openDndPolicySettings() }
                    )
                }
            }

            // Continue Playing Hero Row
            if (uiState.recentlyPlayed.isNotEmpty() && uiState.searchQuery.isBlank()) {
                item(
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "continue_playing_strip"
                ) {
                    Column {
                        Text(
                            text = "Continue Playing",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.recentlyPlayed,
                                key = { "recent_${it.packageName}" },
                                contentType = { "recent_card" }
                            ) { game ->
                                RecentGameCard(
                                    game = game,
                                    hasActiveProfile = hasEffectiveProfile(
                                        profile = uiState.profilesByPackage[game.packageName],
                                        defaultProfile = uiState.defaultProfile
                                    ),
                                    onClick = { viewModel.launchGame(game.packageName) },
                                    onLongClick = { selectedGameForDetail = game }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }

            // Filter Chips Row (Favorites + Collections)
            item(
                span = { GridItemSpan(maxLineSpan) },
                contentType = "filter_chips_row"
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(contentType = "filter_chip") {
                        FilterChip(
                            selected = uiState.favoritesOnly,
                            onClick = viewModel::onToggleFavoritesOnly,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Favorites") },
                            modifier = Modifier.gamepadFocusRing(ChipShape)
                        )
                    }
                    items(
                        items = uiState.collections,
                        key = { "col_${it.id}" },
                        contentType = { "filter_chip" }
                    ) { collection ->
                        FilterChip(
                            selected = uiState.selectedCollectionId == collection.id,
                            onClick = { viewModel.onSelectCollection(collection.id) },
                            label = { Text(collection.name) },
                            modifier = Modifier.gamepadFocusRing(ChipShape)
                        )
                    }
                    item(contentType = "new_tag_chip") {
                        AssistChip(
                            onClick = { showNewCollectionDialog = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("New Tag") },
                            modifier = Modifier.gamepadFocusRing(ChipShape)
                        )
                    }
                }
            }

            // Library Grid or Empty State
            if (uiState.games.isEmpty()) {
                item(
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "empty_state"
                ) {
                    EmptyLibraryState(
                        onManageApps = { showAddManageApps = true }
                    )
                }
            } else {
                items(
                    items = uiState.games,
                    key = { it.packageName },
                    contentType = { uiState.cardLayoutStyle }
                ) { game ->
                    GameGridTile(
                        game = game,
                        profile = uiState.profilesByPackage[game.packageName],
                        cardLayoutStyle = uiState.cardLayoutStyle,
                        onClick = { viewModel.launchGame(game.packageName) },
                        onLongClick = { selectedGameForDetail = game }
                    )
                }
            }
        }

        // Subtle status bar & top bar gradient scrim + scroll-hiding CenterAlignedTopAppBar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            bgColor.copy(alpha = 0.88f),
                            bgColor.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            val topBarVisible by remember(scrollBehavior) {
                derivedStateOf { scrollBehavior.state.collapsedFraction < 0.9f }
            }
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Slate",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                },
                windowInsets = WindowInsets.statusBars,
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                modifier = Modifier.focusProperties {
                    canFocus = topBarVisible && !isAnyOverlayOpen
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) viewModel.onSearchQueryChange("")
                        },
                        modifier = Modifier.gamepadFocusRing(CircleShape)
                    ) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.gamepadFocusRing(CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort games"
                        )
                    }

                    IconButton(
                        onClick = { showAddManageApps = true },
                        modifier = Modifier.gamepadFocusRing(CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Add or manage apps"
                        )
                    }
                }
            )

            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    placeholder = { Text("Search games...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // In-window Haze frosted overlays (siblings of haze sources)
        SortPopoutMenu(
            expanded = showSortMenu,
            selectedOrder = uiState.sortOrder,
            onSelectOrder = viewModel::onSortOrderChange,
            onDismiss = { showSortMenu = false }
        )

        if (showAddManageApps) {
            AddManageAppsSheet(
                allApps = uiState.allInstalledApps,
                onToggleAppIncluded = viewModel::setAppIncluded,
                onDismiss = { showAddManageApps = false }
            )
        }

        selectedGameForDetail?.let { game ->
            val latestGame = uiState.allInstalledApps.find { it.packageName == game.packageName }
            if (latestGame == null) {
                selectedGameForDetail = null
            } else {
                val collectionIds by viewModel.observeCollectionIdsForGame(latestGame.packageName)
                    .collectAsStateWithLifecycle(initialValue = emptyList())

                GameDetailSheet(
                    game = latestGame,
                    profile = uiState.profilesByPackage[latestGame.packageName],
                    defaultProfile = uiState.defaultProfile,
                    collections = uiState.collections,
                    gameCollectionIds = collectionIds.toSet(),
                    maxMediaVolume = uiState.maxMediaVolume,
                    hasDndPermission = uiState.hasDndPermission,
                    hasWriteSettingsPermission = uiState.hasWriteSettingsPermission,
                    onLaunch = { viewModel.launchGame(latestGame.packageName) },
                    onToggleFavorite = { fav -> viewModel.setFavorite(latestGame.packageName, fav) },
                    onHideGame = { viewModel.setHidden(latestGame.packageName, true) },
                    onSaveCustomTitle = { title -> viewModel.updateCustomTitle(latestGame.packageName, title) },
                    onPickCustomCover = { uri -> viewModel.setCustomCover(latestGame.packageName, uri) },
                    onResetCustomCover = { viewModel.resetCustomCover(latestGame.packageName) },
                    onSaveProfile = viewModel::saveProfile,
                    onToggleCollection = { colId, currentlyIn ->
                        viewModel.toggleGameInCollection(latestGame.packageName, colId, currentlyIn)
                    },
                    onDismiss = { selectedGameForDetail = null }
                )
            }
        }
    }

    if (showNewCollectionDialog) {
        NewCollectionDialog(
            onCreate = { name ->
                viewModel.createCollection(name)
                showNewCollectionDialog = false
            },
            onDismiss = { showNewCollectionDialog = false }
        )
    }
}

@Composable
private fun PermissionBannerCard(
    needsUsageStats: Boolean,
    needsDnd: Boolean,
    onGrantUsage: () -> Unit,
    onGrantDnd: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Optional Permissions",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Grant access for local playtime tracking and Auto-DND game profiles.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (needsUsageStats) {
                    OutlinedButton(
                        onClick = onGrantUsage,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.gamepadFocusRing(RoundedCornerShape(10.dp))
                    ) {
                        Text("Usage Access")
                    }
                }
                if (needsDnd) {
                    OutlinedButton(
                        onClick = onGrantDnd,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.gamepadFocusRing(RoundedCornerShape(10.dp))
                    ) {
                        Text("DND Access")
                    }
                }
            }
        }
    }
}

private fun hasEffectiveProfile(
    profile: GameProfile?,
    defaultProfile: DefaultLaunchProfile
): Boolean {
    val autoDnd = when {
        profile?.autoDndOverride != null -> profile.autoDndOverride
        profile?.autoDndEnabled == true -> true
        else -> defaultProfile.autoDndEnabled
    }
    val volume = profile?.mediaVolumeLevel ?: defaultProfile.mediaVolumeLevel
    val brightness = profile?.brightnessLevel ?: defaultProfile.brightnessLevel
    return autoDnd || volume != null || brightness != null
}

private val ChipShape = RoundedCornerShape(8.dp)
private val RecentCardShape = RoundedCornerShape(18.dp)
private val RecentIconShape = RoundedCornerShape(12.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentGameCard(
    game: Game,
    hasActiveProfile: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = RecentCardShape,
        modifier = Modifier
            .width(176.dp)
            .gamepadFocusRing(RecentCardShape)
            .clip(RecentCardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(46.dp)) {
                AppIconImage(
                    iconPath = game.customCoverPath ?: game.iconPath,
                    contentDescription = game.displayTitle,
                    modifier = Modifier.fillMaxSize(),
                    shape = RecentIconShape,
                    maxDecodePx = 192
                )
                if (hasActiveProfile) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Launch profile active",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(3.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatLastPlayed(game.lastPlayedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val TileShape = RoundedCornerShape(18.dp)
private val PosterIconShape = RoundedCornerShape(14.dp)
private val PosterScrimBrush = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        Color.Black.copy(alpha = 0.78f)
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameGridTile(
    game: Game,
    profile: GameProfile?,
    cardLayoutStyle: CardLayoutStyle,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val shape = TileShape
    val hasProfile = profile != null && (
        profile.autoDndOverride != null ||
            profile.autoDndEnabled ||
            profile.mediaVolumeLevel != null ||
            profile.brightnessLevel != null
        )

    if (cardLayoutStyle == CardLayoutStyle.POSTER) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .gamepadFocusRing(shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            val coverPath = game.customCoverPath
            if (coverPath != null) {
                AppIconImage(
                    iconPath = coverPath,
                    contentDescription = game.displayTitle,
                    modifier = Modifier.fillMaxSize(),
                    shape = shape
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    AppIconImage(
                        iconPath = game.iconPath,
                        contentDescription = game.displayTitle,
                        modifier = Modifier
                            .size(56.dp)
                            .padding(bottom = 8.dp),
                        shape = PosterIconShape,
                        maxDecodePx = 192
                    )
                }
            }

            // Bottom gradient scrim + title overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(PosterScrimBrush)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (game.isFavorite) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favorite",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(4.dp)
                    )
                }
            }

            if (hasProfile) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Profile configured",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(4.dp)
                    )
                }
            }
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .gamepadFocusRing(shape)
                .clip(shape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                AppIconImage(
                    iconPath = game.customCoverPath ?: game.iconPath,
                    contentDescription = game.displayTitle,
                    modifier = Modifier.fillMaxSize(),
                    shape = shape
                )

                if (game.isFavorite) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorite",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }

                if (hasProfile) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Profile configured",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = game.displayTitle,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EmptyLibraryState(
    onManageApps: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.SportsEsports,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
        Text(
            text = "No games in your library yet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Install a game or manually add emulators and apps from your device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        OutlinedButton(
            onClick = onManageApps,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.gamepadFocusRing(RoundedCornerShape(12.dp))
        ) {
            Text("Add / Manage Apps")
        }
    }
}

@Composable
private fun NewCollectionDialog(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Collection") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("e.g., Retro, Co-op, Indie") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name) },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
