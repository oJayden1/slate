package com.cartridge.hub.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Game(
    val packageName: String,
    val title: String,
    val customTitle: String? = null,
    val iconPath: String? = null,
    val customCoverPath: String? = null,
    val isDetectedGame: Boolean = false,
    val isManuallyAdded: Boolean = false,
    val isHidden: Boolean = false,
    val isFavorite: Boolean = false,
    val totalPlaytimeMs: Long = 0L,
    val lastPlayedAt: Long? = null,
    val installedAt: Long = 0L
) {
    val displayTitle: String
        get() = customTitle?.takeIf { it.isNotBlank() } ?: title
}

enum class GameSortOrder {
    RECENTLY_PLAYED,
    MOST_PLAYED,
    ALPHABETICAL
}
