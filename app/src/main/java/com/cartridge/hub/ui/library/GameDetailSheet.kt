package com.cartridge.hub.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cartridge.hub.domain.model.DefaultLaunchProfile
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.model.GameCollection
import com.cartridge.hub.domain.model.GameProfile
import com.cartridge.hub.ui.components.AppIconImage
import com.cartridge.hub.ui.components.FrostedBottomSheet
import com.cartridge.hub.ui.components.formatLastPlayed
import com.cartridge.hub.ui.components.formatPlaytime
import com.cartridge.hub.ui.components.gamepadFocusRing
import com.cartridge.hub.ui.components.openDndPolicySettings
import com.cartridge.hub.ui.components.openWriteSettings
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameDetailSheet(
    game: Game,
    profile: GameProfile?,
    defaultProfile: DefaultLaunchProfile,
    collections: List<GameCollection>,
    gameCollectionIds: Set<Long>,
    maxMediaVolume: Int,
    hasDndPermission: Boolean,
    hasWriteSettingsPermission: Boolean,
    onLaunch: () -> Unit,
    onToggleFavorite: (Boolean) -> Unit,
    onHideGame: () -> Unit,
    onSaveCustomTitle: (String?) -> Unit,
    onPickCustomCover: (Uri) -> Unit,
    onResetCustomCover: () -> Unit,
    onSaveProfile: (GameProfile) -> Unit,
    onToggleCollection: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomCover(uri)
    }

    var customTitleInput by remember(game.packageName, game.customTitle) {
        mutableStateOf(game.customTitle ?: "")
    }
    var autoDndOverride by remember(profile) {
        mutableStateOf(
            profile?.autoDndOverride ?: if (profile?.autoDndEnabled == true) true else null
        )
    }
    var volumeOverrideEnabled by remember(profile) {
        mutableStateOf(profile?.mediaVolumeLevel != null)
    }
    var volumeLevel by remember(profile, defaultProfile) {
        mutableStateOf(
            (profile?.mediaVolumeLevel ?: defaultProfile.mediaVolumeLevel ?: (maxMediaVolume / 2)).toFloat()
        )
    }
    var brightnessOverrideEnabled by remember(profile) {
        mutableStateOf(profile?.brightnessLevel != null)
    }
    var brightnessLevel by remember(profile, defaultProfile) {
        mutableStateOf(
            (profile?.brightnessLevel ?: defaultProfile.brightnessLevel ?: 180).toFloat()
        )
    }

    fun persistProfile(
        dndOverride: Boolean? = autoDndOverride,
        volEnabled: Boolean = volumeOverrideEnabled,
        vol: Float = volumeLevel,
        brightEnabled: Boolean = brightnessOverrideEnabled,
        bright: Float = brightnessLevel
    ) {
        onSaveProfile(
            GameProfile(
                packageName = game.packageName,
                autoDndEnabled = dndOverride == true,
                autoDndOverride = dndOverride,
                mediaVolumeLevel = if (volEnabled) vol.roundToInt().coerceIn(0, maxMediaVolume) else null,
                brightnessLevel = if (brightEnabled) bright.roundToInt().coerceIn(0, 255) else null
            )
        )
    }

    FrostedBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconImage(
                    iconPath = game.customCoverPath ?: game.iconPath,
                    contentDescription = game.displayTitle,
                    modifier = Modifier.size(64.dp),
                    shape = RoundedCornerShape(16.dp),
                    maxDecodePx = 192
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${formatPlaytime(game.totalPlaytimeMs)} played • ${formatLastPlayed(game.lastPlayedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onToggleFavorite(!game.isFavorite) },
                    modifier = Modifier.gamepadFocusRing(RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (game.isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (game.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Launch + Hide Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onLaunch()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .gamepadFocusRing(RoundedCornerShape(14.dp))
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Launch")
                }
                OutlinedButton(
                    onClick = {
                        onHideGame()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .gamepadFocusRing(RoundedCornerShape(14.dp))
                ) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hide")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // Launch Profile Section
            Text(
                text = "Launch Profile",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )

            // Auto-DND (Use Global Default vs Custom On/Off)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        if (!hasDndPermission) {
                            TextButton(
                                onClick = { context.openDndPolicySettings() },
                                modifier = Modifier.padding(0.dp)
                            ) {
                                Text("Grant DND access in Settings")
                            }
                        } else {
                            val defaultLabel = if (defaultProfile.autoDndEnabled) "On" else "Off"
                            Text(
                                text = when (autoDndOverride) {
                                    null -> "Use Global Default ($defaultLabel)"
                                    true -> "Custom override: On"
                                    false -> "Custom override: Off"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.padding(start = 36.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options: List<Pair<Boolean?, String>> = listOf(
                        null to "Global Default",
                        true to "On",
                        false to "Off"
                    )
                    options.forEach { (value, label) ->
                        FilterChip(
                            selected = autoDndOverride == value,
                            onClick = {
                                autoDndOverride = value
                                persistProfile(dndOverride = value)
                            },
                            label = { Text(label) },
                            modifier = Modifier.gamepadFocusRing(RoundedCornerShape(8.dp))
                        )
                    }
                }
            }

            // Media Volume Preset
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            text = if (volumeOverrideEnabled) {
                                val lvl = volumeLevel.roundToInt()
                                if (lvl == 0) "Custom override: Instant mute (0)" else "Custom override: Level $lvl / $maxMediaVolume"
                            } else {
                                val globalVol = defaultProfile.mediaVolumeLevel
                                if (globalVol != null) {
                                    "Use Global Default (Level $globalVol)"
                                } else {
                                    "Use Global Default (Off)"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = volumeOverrideEnabled,
                        onCheckedChange = {
                            volumeOverrideEnabled = it
                            persistProfile(volEnabled = it)
                        }
                    )
                }
                if (volumeOverrideEnabled) {
                    Slider(
                        value = volumeLevel,
                        onValueChange = { volumeLevel = it },
                        onValueChangeFinished = { persistProfile() },
                        valueRange = 0f..maxMediaVolume.toFloat(),
                        steps = (maxMediaVolume - 1).coerceAtLeast(0),
                        modifier = Modifier.padding(start = 36.dp)
                    )
                }
            }

            // Brightness Override
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        if (!hasWriteSettingsPermission) {
                            TextButton(onClick = { context.openWriteSettings() }) {
                                Text("Grant Modify System Settings")
                            }
                        } else {
                            Text(
                                text = if (brightnessOverrideEnabled) {
                                    "Custom override: ${(brightnessLevel / 255f * 100).roundToInt()}%"
                                } else {
                                    val globalBright = defaultProfile.brightnessLevel
                                    if (globalBright != null) {
                                        "Use Global Default (${(globalBright / 255f * 100).roundToInt()}%)"
                                    } else {
                                        "Use Global Default (Off)"
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = brightnessOverrideEnabled,
                        enabled = hasWriteSettingsPermission || brightnessOverrideEnabled,
                        onCheckedChange = {
                            brightnessOverrideEnabled = it
                            persistProfile(brightEnabled = it)
                        }
                    )
                }
                if (brightnessOverrideEnabled && hasWriteSettingsPermission) {
                    Slider(
                        value = brightnessLevel,
                        onValueChange = { brightnessLevel = it },
                        onValueChangeFinished = { persistProfile() },
                        valueRange = 10f..255f,
                        modifier = Modifier.padding(start = 36.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // Custom Display Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customTitleInput,
                    onValueChange = { customTitleInput = it },
                    label = { Text("Custom Display Title") },
                    placeholder = { Text(game.title) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { onSaveCustomTitle(customTitleInput) }
                ) {
                    Text("Save")
                }
            }

            // Cover Art Picker & Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .gamepadFocusRing(RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (game.customCoverPath != null) "Change Cover Art" else "Set Cover Art")
                }

                if (game.customCoverPath != null) {
                    TextButton(
                        onClick = onResetCustomCover,
                        modifier = Modifier.gamepadFocusRing(RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset to App Icon")
                    }
                }
            }

            // Collections
            if (collections.isNotEmpty()) {
                Text(
                    text = "Collections",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    collections.forEach { collection ->
                        val selected = collection.id in gameCollectionIds
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleCollection(collection.id, selected) },
                            label = { Text(collection.name) },
                            modifier = Modifier.gamepadFocusRing(RoundedCornerShape(8.dp))
                        )
                    }
                }
            }
        }
    }
}
