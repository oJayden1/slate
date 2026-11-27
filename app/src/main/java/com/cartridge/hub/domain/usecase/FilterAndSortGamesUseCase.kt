package com.cartridge.hub.domain.usecase

import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.model.GameSortOrder
import javax.inject.Inject

class FilterAndSortGamesUseCase @Inject constructor() {

    operator fun invoke(
        games: List<Game>,
        searchQuery: String = "",
        favoritesOnly: Boolean = false,
        collectionPackageNames: Set<String>? = null,
        sortOrder: GameSortOrder = GameSortOrder.RECENTLY_PLAYED
    ): List<Game> {
        val trimmedQuery = searchQuery.trim()

        val filtered = games.filter { game ->
            val matchesQuery = trimmedQuery.isEmpty() ||
                game.displayTitle.contains(trimmedQuery, ignoreCase = true) ||
                game.packageName.contains(trimmedQuery, ignoreCase = true)
            val matchesFavorite = !favoritesOnly || game.isFavorite
            val matchesCollection = collectionPackageNames == null ||
                game.packageName in collectionPackageNames

            matchesQuery && matchesFavorite && matchesCollection
        }

        return when (sortOrder) {
            GameSortOrder.RECENTLY_PLAYED -> filtered.sortedWith(
                compareByDescending<Game> { it.lastPlayedAt ?: Long.MIN_VALUE }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle }
            )
            GameSortOrder.MOST_PLAYED -> filtered.sortedWith(
                compareByDescending<Game> { it.totalPlaytimeMs }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle }
            )
            GameSortOrder.ALPHABETICAL -> filtered.sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle }
            )
        }
    }
}
