package com.cartridge.hub.data.repository

import com.cartridge.hub.data.local.dao.GameDao
import com.cartridge.hub.data.local.entity.toDomain
import com.cartridge.hub.data.local.entity.toEntity
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.model.PlaytimeStatsUpdate
import com.cartridge.hub.domain.repository.GameRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepositoryImpl @Inject constructor(
    private val gameDao: GameDao
) : GameRepository {

    override fun observeVisibleGames(): Flow<List<Game>> =
        gameDao.observeVisibleGames()
            .map { entities -> entities.map { it.toDomain() } }
            .distinctUntilChanged()

    override fun observeAllGames(): Flow<List<Game>> =
        gameDao.observeAllGames()
            .map { entities -> entities.map { it.toDomain() } }
            .distinctUntilChanged()

    override fun observeRecentlyPlayedGames(limit: Int): Flow<List<Game>> =
        gameDao.observeRecentlyPlayedGames(limit)
            .map { entities -> entities.map { it.toDomain() } }
            .distinctUntilChanged()

    override suspend fun getTopWidgetGames(limit: Int): List<Game> =
        gameDao.getTopWidgetGames(limit).map { it.toDomain() }

    override suspend fun getGame(packageName: String): Game? =
        gameDao.getGame(packageName)?.toDomain()

    override suspend fun upsertGames(games: List<Game>) {
        if (games.isNotEmpty()) {
            gameDao.upsertGames(games.map { it.toEntity() })
        }
    }

    override suspend fun upsertGame(game: Game) {
        gameDao.upsertGame(game.toEntity())
    }

    override suspend fun deleteByPackageName(packageName: String) {
        gameDao.deleteByPackageName(packageName)
    }

    override suspend fun setFavorite(packageName: String, isFavorite: Boolean) {
        gameDao.setFavorite(packageName, isFavorite)
    }

    override suspend fun setHidden(packageName: String, isHidden: Boolean) {
        gameDao.setHidden(packageName, isHidden)
    }

    override suspend fun setManuallyAdded(packageName: String, isManuallyAdded: Boolean) {
        gameDao.setManuallyAdded(packageName, isManuallyAdded)
    }

    override suspend fun updateCustomTitle(packageName: String, customTitle: String?) {
        gameDao.updateCustomTitle(packageName, customTitle)
    }

    override suspend fun updateCustomCoverPath(packageName: String, customCoverPath: String?) {
        gameDao.updateCustomCoverPath(packageName, customCoverPath)
    }

    override suspend fun updatePlaytimeStats(
        packageName: String,
        totalPlaytimeMs: Long,
        lastPlayedAt: Long?
    ) {
        gameDao.updatePlaytimeStats(packageName, totalPlaytimeMs, lastPlayedAt)
    }

    override suspend fun updatePlaytimeStatsBatch(updates: List<PlaytimeStatsUpdate>) {
        if (updates.isNotEmpty()) {
            gameDao.updatePlaytimeStatsBatch(updates)
        }
    }
}
