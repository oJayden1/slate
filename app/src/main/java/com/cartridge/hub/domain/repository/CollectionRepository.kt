package com.cartridge.hub.domain.repository

import com.cartridge.hub.domain.model.GameCollection
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {
    fun observeCollections(): Flow<List<GameCollection>>
    fun observePackageNamesInCollection(collectionId: Long): Flow<List<String>>
    fun observeCollectionIdsForGame(packageName: String): Flow<List<Long>>
    suspend fun createCollection(name: String): Long
    suspend fun renameCollection(collectionId: Long, newName: String)
    suspend fun deleteCollection(collectionId: Long)
    suspend fun addGameToCollection(packageName: String, collectionId: Long)
    suspend fun removeGameFromCollection(packageName: String, collectionId: Long)
}
