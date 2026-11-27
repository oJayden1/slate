package com.cartridge.hub.domain.repository

import com.cartridge.hub.domain.model.GameProfile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observeProfile(packageName: String): Flow<GameProfile?>
    fun observeAllProfiles(): Flow<List<GameProfile>>
    suspend fun getProfile(packageName: String): GameProfile?
    suspend fun upsertProfile(profile: GameProfile)
    suspend fun deleteProfile(packageName: String)
}
