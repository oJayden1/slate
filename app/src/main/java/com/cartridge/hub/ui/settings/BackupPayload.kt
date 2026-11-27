package com.cartridge.hub.ui.settings

import com.cartridge.hub.domain.model.DefaultLaunchProfile
import com.cartridge.hub.domain.model.GameProfile
import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val defaultProfile: DefaultLaunchProfile? = null,
    val gameOverrides: List<GameOverrideBackup> = emptyList(),
    val profiles: List<GameProfile> = emptyList(),
    val collections: List<CollectionBackup> = emptyList()
)

@Serializable
data class GameOverrideBackup(
    val packageName: String,
    val customTitle: String? = null,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isManuallyAdded: Boolean = false
)

@Serializable
data class CollectionBackup(
    val name: String,
    val packageNames: List<String> = emptyList()
)
