package com.cartridge.hub.data.repository

import com.cartridge.hub.data.local.dao.CollectionDao
import com.cartridge.hub.data.local.entity.CollectionEntity
import com.cartridge.hub.data.local.entity.GameCollectionCrossRef
import com.cartridge.hub.data.local.entity.toDomain
import com.cartridge.hub.domain.model.GameCollection
import com.cartridge.hub.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CollectionRepositoryImpl @Inject constructor(
    private val collectionDao: CollectionDao
) : CollectionRepository {

    override fun observeCollections(): Flow<List<GameCollection>> =
        collectionDao.observeCollections().map { entities -> entities.map { it.toDomain() } }

    override fun observePackageNamesInCollection(collectionId: Long): Flow<List<String>> =
        collectionDao.observePackageNamesInCollection(collectionId)

    override fun observeCollectionIdsForGame(packageName: String): Flow<List<Long>> =
        collectionDao.observeCollectionIdsForGame(packageName)

    override suspend fun createCollection(name: String): Long =
        collectionDao.insertCollection(CollectionEntity(name = name.trim()))

    override suspend fun renameCollection(collectionId: Long, newName: String) {
        collectionDao.renameCollection(collectionId, newName.trim())
    }

    override suspend fun deleteCollection(collectionId: Long) {
        collectionDao.deleteCollection(collectionId)
    }

    override suspend fun addGameToCollection(packageName: String, collectionId: Long) {
        collectionDao.addGameToCollection(GameCollectionCrossRef(packageName, collectionId))
    }

    override suspend fun removeGameFromCollection(packageName: String, collectionId: Long) {
        collectionDao.removeGameFromCollection(packageName, collectionId)
    }
}
