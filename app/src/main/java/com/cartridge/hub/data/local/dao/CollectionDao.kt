package com.cartridge.hub.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cartridge.hub.data.local.entity.CollectionEntity
import com.cartridge.hub.data.local.entity.GameCollectionCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {
    @Query("SELECT * FROM collections ORDER BY name COLLATE NOCASE ASC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT packageName FROM game_collection_cross_ref WHERE collectionId = :collectionId")
    fun observePackageNamesInCollection(collectionId: Long): Flow<List<String>>

    @Query("SELECT collectionId FROM game_collection_cross_ref WHERE packageName = :packageName")
    fun observeCollectionIdsForGame(packageName: String): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCollection(collection: CollectionEntity): Long

    @Query("UPDATE collections SET name = :newName WHERE id = :collectionId")
    suspend fun renameCollection(collectionId: Long, newName: String)

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollection(collectionId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addGameToCollection(crossRef: GameCollectionCrossRef)

    @Query(
        """
        DELETE FROM game_collection_cross_ref
        WHERE packageName = :packageName AND collectionId = :collectionId
        """
    )
    suspend fun removeGameFromCollection(packageName: String, collectionId: Long)
}
