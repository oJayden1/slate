package com.cartridge.hub.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import com.cartridge.hub.data.local.CardLayoutStyle
import com.cartridge.hub.data.local.ThemeMode
import com.cartridge.hub.ui.components.OnResumeEffect
import com.cartridge.hub.ui.components.gamepadFocusRing
import com.cartridge.hub.ui.components.hazeSourceIfAvailable
import com.cartridge.hub.ui.components.openDndPolicySettings
import com.cartridge.hub.ui.components.openNotificationSettings
import com.cartridge.hub.ui.components.openUsageAccessSettings
import com.cartridge.hub.ui.components.openWriteSettings
import com.cartridge.hub.ui.navigation.FloatingBarScrollState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    floatingBarScrollState: FloatingBarScrollState? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    OnResumeEffect {
        viewModel.refreshPermissions()
    }

    LaunchedEffect(listState.canScrollForward, listState.canScrollBackward) {
        if (!listState.canScrollForward && !listState.canScrollBackward) {
            scrollBehavior.state.heightOffset = 0f
            floatingBarScrollState?.show()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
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

    Box(modifier = containerModifier) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                top = statusBarTop + 68.dp,
                end = 16.dp,
                bottom = 120.dp + navBarBottom
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .hazeSourceIfAvailable()
        ) {
            // Appearance & Grid
            item {
                Text(
                    text = "Appearance & Layout",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Theme", style = MaterialTheme.typography.bodyLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    val label = when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    }
                                    FilterChip(
                                        selected = uiState.themeMode == mode,
                                        onClick = { viewModel.setThemeMode(mode) },
                                        label = { Text(label) },
                                        modifier = Modifier.gamepadFocusRing(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AMOLED Pure Black", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Use #000000 background when in Dark mode",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.useAmoledBlack,
                                enabled = uiState.themeMode != ThemeMode.LIGHT,
                                onCheckedChange = viewModel::setUseAmoledBlack
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Grid Columns", style = MaterialTheme.typography.bodyLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3, 4).forEach { count ->
                                    FilterChip(
                                        selected = uiState.gridColumns == count,
                                        onClick = { viewModel.setGridColumns(count) },
                                        label = { Text("$count Cols") },
                                        modifier = Modifier.gamepadFocusRing(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Card Layout", style = MaterialTheme.typography.bodyLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CardLayoutStyle.entries.forEach { style ->
                                    val label = when (style) {
                                        CardLayoutStyle.SQUARE -> "Square"
                                        CardLayoutStyle.POSTER -> "2:3 Poster"
                                    }
                                    FilterChip(
                                        selected = uiState.cardLayoutStyle == style,
                                        onClick = { viewModel.setCardLayoutStyle(style) },
                                        label = { Text(label) },
                                        modifier = Modifier.gamepadFocusRing(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Default Launch Profile
            item {
                Text(
                    text = "Default Launch Profile",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val defaultProf = uiState.defaultProfile
                    var volumeSlider by remember(defaultProf.mediaVolumeLevel, uiState.maxMediaVolume) {
                        mutableStateOf((defaultProf.mediaVolumeLevel ?: (uiState.maxMediaVolume / 2)).toFloat())
                    }
                    var brightnessSlider by remember(defaultProf.brightnessLevel) {
                        mutableStateOf((defaultProf.brightnessLevel ?: 180).toFloat())
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Applied to every game unless overridden in that game's profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Auto-DND
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .gamepadFocusRing(RoundedCornerShape(12.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.DoNotDisturbOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto Do Not Disturb", style = MaterialTheme.typography.bodyLarge)
                                if (!uiState.hasDndPermission) {
                                    TextButton(
                                        onClick = { context.openDndPolicySettings() },
                                        modifier = Modifier.padding(0.dp)
                                    ) {
                                        Text("Grant DND access")
                                    }
                                } else {
                                    Text(
                                        "Silence notifications while playing",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = defaultProf.autoDndEnabled,
                                onCheckedChange = viewModel::setDefaultAutoDnd
                            )
                        }

                        // Media Volume
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .gamepadFocusRing(RoundedCornerShape(12.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Media Volume", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = if (defaultProf.mediaVolumeLevel != null) {
                                            val lvl = volumeSlider.roundToInt()
                                            if (lvl == 0) "Instant mute (0)" else "Level $lvl / ${uiState.maxMediaVolume}"
                                        } else {
                                            "Keep system volume"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = defaultProf.mediaVolumeLevel != null,
                                    onCheckedChange = { enabled ->
                                        viewModel.setDefaultMediaVolume(
                                            if (enabled) volumeSlider.roundToInt().coerceIn(0, uiState.maxMediaVolume) else null
                                        )
                                    }
                                )
                            }
                            if (defaultProf.mediaVolumeLevel != null) {
                                Slider(
                                    value = volumeSlider,
                                    onValueChange = { volumeSlider = it },
                                    onValueChangeFinished = {
                                        viewModel.setDefaultMediaVolume(
                                            volumeSlider.roundToInt().coerceIn(0, uiState.maxMediaVolume)
                                        )
                                    },
                                    valueRange = 0f..uiState.maxMediaVolume.toFloat(),
                                    steps = (uiState.maxMediaVolume - 1).coerceAtLeast(0),
                                    modifier = Modifier.padding(start = 36.dp)
                                )
                            }
                        }

                        // Brightness
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .gamepadFocusRing(RoundedCornerShape(12.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Brightness6,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Brightness", style = MaterialTheme.typography.bodyLarge)
                                    if (!uiState.hasWriteSettingsPermission) {
                                        TextButton(onClick = { context.openWriteSettings() }) {
                                            Text("Grant Modify System Settings")
                                        }
                                    } else {
                                        Text(
                                            text = if (defaultProf.brightnessLevel != null) {
                                                "${(brightnessSlider / 255f * 100).roundToInt()}%"
                                            } else {
                                                "Keep system brightness"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = defaultProf.brightnessLevel != null,
                                    enabled = uiState.hasWriteSettingsPermission || defaultProf.brightnessLevel != null,
                                    onCheckedChange = { enabled ->
                                        viewModel.setDefaultBrightness(
                                            if (enabled) brightnessSlider.roundToInt().coerceIn(10, 255) else null
                                        )
                                    }
                                )
                            }
                            if (defaultProf.brightnessLevel != null && uiState.hasWriteSettingsPermission) {
                                Slider(
                                    value = brightnessSlider,
                                    onValueChange = { brightnessSlider = it },
                                    onValueChangeFinished = {
                                        viewModel.setDefaultBrightness(
                                            brightnessSlider.roundToInt().coerceIn(10, 255)
                                        )
                                    },
                                    valueRange = 10f..255f,
                                    modifier = Modifier.padding(start = 36.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                        // Protect headphone volume
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .gamepadFocusRing(RoundedCornerShape(12.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Protect headphone volume", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Skip volume overrides when wired, USB, or Bluetooth headphones are active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = defaultProf.skipVolumeOnHeadphones,
                                onCheckedChange = viewModel::setSkipVolumeOnHeadphones
                            )
                        }

                        // Restore on screen off
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .gamepadFocusRing(RoundedCornerShape(12.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.ScreenLockPortrait,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Restore on screen off", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Automatically restore system settings when the screen turns off",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.restoreProfileOnScreenOff,
                                onCheckedChange = viewModel::setRestoreProfileOnScreenOff
                            )
                        }
                    }
                }
            }

            // Permissions Status
            item {
                Text(
                    text = "System Permissions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PermissionStatusRow(
                            title = "Usage Access",
                            description = "Local playtime & 7-day history",
                            granted = uiState.hasUsageStatsPermission,
                            onAction = { context.openUsageAccessSettings() }
                        )
                        PermissionStatusRow(
                            title = "Do Not Disturb Access",
                            description = "Auto-DND per-game launch profile",
                            granted = uiState.hasDndPermission,
                            onAction = { context.openDndPolicySettings() }
                        )
                        PermissionStatusRow(
                            title = "Modify System Settings",
                            description = "Optional per-game brightness override",
                            granted = uiState.hasWriteSettingsPermission,
                            onAction = { context.openWriteSettings() }
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            PermissionStatusRow(
                                title = "Notifications",
                                description = "Show active profile restore shortcut",
                                granted = uiState.hasNotificationPermission,
                                onAction = { context.openNotificationSettings() }
                            )
                        }
                    }
                }
            }

            // Local Backup
            item {
                Text(
                    text = "Local Backup (Offline)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Export or import your game profiles, custom titles, favorites, and collections as a local JSON file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { exportLauncher.launch("slate-backup.json") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .gamepadFocusRing(RoundedCornerShape(12.dp))
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .gamepadFocusRing(RoundedCornerShape(12.dp))
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import")
                            }
                        }
                    }
                }
            }

            // Offline Guarantee Footer
            item {
                Text(
                    text = "Slate v1.0.0 • 100% Offline • Zero Network Permissions",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }

        val topBarVisible by remember(scrollBehavior) {
            derivedStateOf { scrollBehavior.state.collapsedFraction < 0.9f }
        }
        Box(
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
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Settings",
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
                modifier = Modifier.focusProperties { canFocus = topBarVisible }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp + navBarBottom)
        )
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    description: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = null,
            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(
            onClick = onAction,
            modifier = Modifier.gamepadFocusRing(RoundedCornerShape(8.dp))
        ) {
            Text(if (granted) "Manage" else "Grant")
        }
    }
}
