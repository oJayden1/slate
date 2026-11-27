package com.cartridge.hub.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class GameProfile(
    val packageName: String,
    val autoDndEnabled: Boolean = false,
    val autoDndOverride: Boolean? = null, // null = use global default, true/false = explicit override
    val mediaVolumeLevel: Int? = null,    // 0..maxVolume, null = use global default
    val brightnessLevel: Int? = null      // 0..255, null = use global default
)

@Immutable
@Serializable
data class DefaultLaunchProfile(
    val autoDndEnabled: Boolean = false,
    val mediaVolumeLevel: Int? = null,
    val brightnessLevel: Int? = null,
    val skipVolumeOnHeadphones: Boolean = true
)

@Immutable
data class EffectiveLaunchProfile(
    val autoDndEnabled: Boolean,
    val mediaVolumeLevel: Int?,
    val brightnessLevel: Int?
)
