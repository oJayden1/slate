package com.cartridge.hub.di

import com.cartridge.hub.data.repository.CollectionRepositoryImpl
import com.cartridge.hub.data.repository.GameRepositoryImpl
import com.cartridge.hub.data.repository.PlaytimeRepositoryImpl
import com.cartridge.hub.data.repository.ProfileRepositoryImpl
import com.cartridge.hub.domain.repository.CollectionRepository
import com.cartridge.hub.domain.repository.GameRepository
import com.cartridge.hub.domain.repository.PlaytimeRepository
import com.cartridge.hub.domain.repository.ProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindGameRepository(impl: GameRepositoryImpl): GameRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindCollectionRepository(impl: CollectionRepositoryImpl): CollectionRepository

    @Binds
    @Singleton
    abstract fun bindPlaytimeRepository(impl: PlaytimeRepositoryImpl): PlaytimeRepository
}
