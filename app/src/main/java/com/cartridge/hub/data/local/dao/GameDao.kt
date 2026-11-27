package com.cartridge.hub.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cartridge.hub.data.local.entity.GameEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query(
        """
        SELECT * FROM games
        WHERE isHidden = 0 AND (isDetectedGame = 1 OR isManuallyAdded = 1)
        ORDER BY COALESCE(customTitle, title) COLLATE NOCASE ASC
        """
    )
    fun observeVisibleGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games ORDER BY COALESCE(customTitle, title) COLLATE NOCASE ASC")
    fun observeAllGames(): Flow<List<GameEntity>>

    @Query(
        """
        SELECT * FROM games
        WHERE isHidden = 0 AND (isDetectedGame = 1 OR isManuallyAdded = 1) AND lastPlayedAt IS NOT NULL AND lastPlayedAt > 0
        ORDER BY lastPlayedAt DESC
        LIMIT :limit
        """
    )
    fun observeRecentlyPlayedGames(limit: Int): Flow<List<GameEntity>>

    @Query(
        """
        SELECT * FROM games
        WHERE isHidden = 0 AND (isDetectedGame = 1 OR isManuallyAdded = 1)
        ORDER BY isFavorite DESC, COALESCE(lastPlayedAt, 0) DESC, COALESCE(customTitle, title) COLLATE NOCASE ASC
        LIMIT :limit
        """
    )
    suspend fun getTopWidgetGames(limit: Int = 4): List<GameEntity>

    @Query("SELECT * FROM games WHERE packageName = :packageName")
    suspend fun getGame(packageName: String): GameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGames(games: List<GameEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGame(game: GameEntity)

    @Query("DELETE FROM games WHERE packageName = :packageName")
    suspend fun deleteByPackageName(packageName: String)

    @Query("UPDATE games SET isFavorite = :isFavorite WHERE packageName = :packageName")
    suspend fun setFavorite(packageName: String, isFavorite: Boolean)

    @Query("UPDATE games SET isHidden = :isHidden WHERE packageName = :packageName")
    suspend fun setHidden(packageName: String, isHidden: Boolean)

    @Query("UPDATE games SET isManuallyAdded = :isManuallyAdded WHERE packageName = :packageName")
    suspend fun setManuallyAdded(packageName: String, isManuallyAdded: Boolean)

    @Query("UPDATE games SET customTitle = :customTitle WHERE packageName = :packageName")
    suspend fun updateCustomTitle(packageName: String, customTitle: String?)

    @Query("UPDATE games SET customCoverPath = :customCoverPath WHERE packageName = :packageName")
    suspend fun updateCustomCoverPath(packageName: String, customCoverPath: String?)

    @Query(
        """
        UPDATE games
        SET totalPlaytimeMs = :totalPlaytimeMs, lastPlayedAt = :lastPlayedAt
        WHERE packageName = :packageName
        """
    )
    suspend fun updatePlaytimeStats(packageName: String, totalPlaytimeMs: Long, lastPlayedAt: Long?)
}
