package com.cartridge.hub.domain.usecase

import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.model.GameSortOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterAndSortGamesUseCaseTest {

    private val useCase = FilterAndSortGamesUseCase()

    private val games = listOf(
        Game(
            packageName = "com.dev.zelda",
            title = "Zelda Emulator",
            customTitle = "Retro Quest",
            isFavorite = true,
            totalPlaytimeMs = 5_000L,
            lastPlayedAt = 100L
        ),
        Game(
            packageName = "com.dev.arcade",
            title = "Arcade Racer",
            isFavorite = false,
            totalPlaytimeMs = 20_000L,
            lastPlayedAt = 300L
        ),
        Game(
            packageName = "com.dev.balatro",
            title = "Balatro",
            isFavorite = true,
            totalPlaytimeMs = 10_000L,
            lastPlayedAt = null
        )
    )

    @Test
    fun `sort by recently played orders by lastPlayedAt descending then alphabetical`() {
        val result = useCase(games, sortOrder = GameSortOrder.RECENTLY_PLAYED)
        assertEquals(
            listOf("com.dev.arcade", "com.dev.zelda", "com.dev.balatro"),
            result.map { it.packageName }
        )
    }

    @Test
    fun `sort by most played orders by totalPlaytimeMs descending`() {
        val result = useCase(games, sortOrder = GameSortOrder.MOST_PLAYED)
        assertEquals(
            listOf("com.dev.arcade", "com.dev.balatro", "com.dev.zelda"),
            result.map { it.packageName }
        )
    }

    @Test
    fun `sort alphabetical uses displayTitle including customTitle`() {
        val result = useCase(games, sortOrder = GameSortOrder.ALPHABETICAL)
        assertEquals(
            listOf("com.dev.arcade", "com.dev.balatro", "com.dev.zelda"),
            result.map { it.packageName }
        )
    }

    @Test
    fun `search query filters by customTitle and packageName`() {
        val byCustom = useCase(games, searchQuery = "retro")
        assertEquals(listOf("com.dev.zelda"), byCustom.map { it.packageName })

        val byPkg = useCase(games, searchQuery = "balatro")
        assertEquals(listOf("com.dev.balatro"), byPkg.map { it.packageName })
    }

    @Test
    fun `favorites and collection filters compose cleanly`() {
        val result = useCase(
            games = games,
            favoritesOnly = true,
            collectionPackageNames = setOf("com.dev.zelda", "com.dev.arcade")
        )
        assertEquals(listOf("com.dev.zelda"), result.map { it.packageName })
    }
}
