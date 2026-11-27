package com.cartridge.hub.data.repository

import com.cartridge.hub.data.local.dao.GameProfileDao
import com.cartridge.hub.data.local.entity.toDomain
import com.cartridge.hub.data.local.entity.toEntity
import com.cartridge.hub.domain.model.GameProfile
import com.cartridge.hub.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val gameProfileDao: GameProfileDao
) : ProfileRepository {

    override fun observeProfile(packageName: String): Flow<GameProfile?> =
        gameProfileDao.observeProfile(packageName).map { it?.toDomain() }

    override fun observeAllProfiles(): Flow<List<GameProfile>> =
        gameProfileDao.observeAllProfiles().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getProfile(packageName: String): GameProfile? =
        gameProfileDao.getProfile(packageName)?.toDomain()

    override suspend fun upsertProfile(profile: GameProfile) {
        gameProfileDao.upsertProfile(profile.toEntity())
    }

    override suspend fun deleteProfile(packageName: String) {
        gameProfileDao.deleteProfile(packageName)
    }
}
