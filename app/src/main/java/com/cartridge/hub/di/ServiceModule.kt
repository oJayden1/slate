package com.cartridge.hub.di

import com.cartridge.hub.data.local.PreferencesManager
import com.cartridge.hub.data.service.AndroidSystemSettingsController
import com.cartridge.hub.data.service.ProfileNotificationController
import com.cartridge.hub.data.service.ProfileOrchestratorImpl
import com.cartridge.hub.domain.service.DefaultProfileStore
import com.cartridge.hub.domain.service.PreLaunchStateStore
import com.cartridge.hub.domain.service.ProfileNotificationManager
import com.cartridge.hub.domain.service.ProfileOrchestrator
import com.cartridge.hub.domain.service.SystemSettingsController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ServiceModule {

    @Binds
    @Singleton
    abstract fun bindSystemSettingsController(
        impl: AndroidSystemSettingsController
    ): SystemSettingsController

    @Binds
    @Singleton
    abstract fun bindPreLaunchStateStore(
        impl: PreferencesManager
    ): PreLaunchStateStore

    @Binds
    @Singleton
    abstract fun bindDefaultProfileStore(
        impl: PreferencesManager
    ): DefaultProfileStore

    @Binds
    @Singleton
    abstract fun bindProfileNotificationManager(
        impl: ProfileNotificationController
    ): ProfileNotificationManager

    @Binds
    @Singleton
    abstract fun bindProfileOrchestrator(
        impl: ProfileOrchestratorImpl
    ): ProfileOrchestrator
}
