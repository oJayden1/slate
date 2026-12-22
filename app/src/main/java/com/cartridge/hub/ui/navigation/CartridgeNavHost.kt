package com.cartridge.hub.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cartridge.hub.ui.components.LocalHazeState
import com.cartridge.hub.ui.components.frostedGlass
import com.cartridge.hub.ui.components.gamepadFocusRing
import com.cartridge.hub.ui.library.LibraryScreen
import com.cartridge.hub.ui.settings.SettingsScreen
import com.cartridge.hub.ui.stats.StatsScreen
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class CartridgeTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    LIBRARY("library", "Library", Icons.Rounded.SportsEsports),
    STATS("stats", "Stats", Icons.Rounded.BarChart),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}

@Stable
class FloatingBarScrollState(
    private val scope: CoroutineScope
) {
    private var offsetPx by mutableFloatStateOf(0f)
    private var animationJob: Job? = null

    var maxOffsetPx by mutableFloatStateOf(300f)
        internal set

    // Only read in graphicsLayer (draw/layout phase), never in composition
    val currentOffsetPx: Float
        get() = offsetPx

    val isHidden: Boolean by derivedStateOf {
        maxOffsetPx > 0f && offsetPx >= maxOffsetPx * 0.9f
    }

    val isCompletelyOffScreen: Boolean by derivedStateOf {
        maxOffsetPx > 0f && offsetPx >= (maxOffsetPx - 1f)
    }

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val delta = available.y
            if (delta != 0f) {
                animationJob?.cancel()
                animationJob = null
                offsetPx = (offsetPx - delta).coerceIn(0f, maxOffsetPx)
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val target = if (offsetPx >= maxOffsetPx * 0.45f) maxOffsetPx else 0f
            animateTo(target)
            return Velocity.Zero
        }
    }

    fun show() {
        animateTo(0f)
    }

    private fun animateTo(target: Float) {
        animationJob?.cancel()
        animationJob = scope.launch {
            animate(
                initialValue = offsetPx,
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ ->
                offsetPx = value
            }
        }
    }
}

@Composable
fun CartridgeApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val scope = rememberCoroutineScope()
    val floatingBarState = remember(scope) { FloatingBarScrollState(scope) }
    val hazeState = remember { HazeState() }

    LaunchedEffect(currentDestination?.route) {
        floatingBarState.show()
    }

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = CartridgeTab.LIBRARY.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(CartridgeTab.LIBRARY.route) {
                        LibraryScreen(floatingBarScrollState = floatingBarState)
                    }
                    composable(CartridgeTab.STATS.route) {
                        StatsScreen(floatingBarScrollState = floatingBarState)
                    }
                    composable(CartridgeTab.SETTINGS.route) {
                        SettingsScreen(floatingBarScrollState = floatingBarState)
                    }
                }

                FloatingBottomBar(
                    currentDestinationRoute = currentDestination,
                    hazeState = hazeState,
                    floatingBarState = floatingBarState,
                    onSelectTab = { tab ->
                        floatingBarState.show()
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                floatingBarState.maxOffsetPx = size.height.toFloat()
                            }
                        }
                        .graphicsLayer {
                            translationY = floatingBarState.currentOffsetPx
                        }
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }
        }
    }
}

private val PillShape = RoundedCornerShape(32.dp)
private val TabItemShape = RoundedCornerShape(24.dp)

@Composable
private fun FloatingBottomBar(
    currentDestinationRoute: androidx.navigation.NavDestination?,
    hazeState: HazeState,
    floatingBarState: FloatingBarScrollState,
    onSelectTab: (CartridgeTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .focusProperties { canFocus = !floatingBarState.isHidden }
            .frostedGlass(
                hazeState = hazeState,
                shape = PillShape,
                enabled = !floatingBarState.isCompletelyOffScreen
            ),
        shape = PillShape,
        color = Color.Transparent,
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CartridgeTab.entries.forEach { tab ->
                val selected = currentDestinationRoute?.hierarchy?.any { it.route == tab.route } == true

                val containerColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                    } else {
                        Color.Transparent
                    },
                    label = "tabContainerColor"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "tabContentColor"
                )

                Row(
                    modifier = Modifier
                        .focusProperties { canFocus = !floatingBarState.isHidden }
                        .gamepadFocusRing(TabItemShape)
                        .clip(TabItemShape)
                        .background(containerColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}
