package com.cartridge.hub.domain.repository

import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.model.PlaytimeStatsUpdate
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    fun observeVisibleGames(): Flow<List<Game>>
    fun observeAllGames(): Flow<List<Game>>
    fun observeRecentlyPlayedGames(limit: Int = 6): Flow<List<Game>>
    suspend fun getTopWidgetGames(limit: Int = 4): List<Game>
    suspend fun getGame(packageName: String): Game?
    suspend fun upsertGames(games: List<Game>)
    suspend fun upsertGame(game: Game)
    suspend fun deleteByPackageName(packageName: String)
    suspend fun setFavorite(packageName: String, isFavorite: Boolean)
    suspend fun setHidden(packageName: String, isHidden: Boolean)
    suspend fun setManuallyAdded(packageName: String, isManuallyAdded: Boolean)
    suspend fun updateCustomTitle(packageName: String, customTitle: String?)
    suspend fun updateCustomCoverPath(packageName: String, customCoverPath: String?)
    suspend fun updatePlaytimeStats(packageName: String, totalPlaytimeMs: Long, lastPlayedAt: Long?)
    suspend fun updatePlaytimeStatsBatch(updates: List<PlaytimeStatsUpdate>)
}
