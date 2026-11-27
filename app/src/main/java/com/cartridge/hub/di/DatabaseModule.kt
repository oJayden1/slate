package com.cartridge.hub.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.cartridge.hub.data.local.CartridgeDatabase
import com.cartridge.hub.data.local.dao.CollectionDao
import com.cartridge.hub.data.local.dao.GameDao
import com.cartridge.hub.data.local.dao.GameProfileDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE game_profiles ADD COLUMN autoDndOverride INTEGER DEFAULT NULL"
            )
            db.execSQL(
                "UPDATE game_profiles SET autoDndOverride = 1 WHERE autoDndEnabled = 1"
            )
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE games ADD COLUMN customCoverPath TEXT DEFAULT NULL"
            )
        }
    }

    @Provides
    @Singleton
    fun provideCartridgeDatabase(
        @ApplicationContext context: Context
    ): CartridgeDatabase = Room.databaseBuilder(
        context,
        CartridgeDatabase::class.java,
        "cartridge.db"
    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

    @Provides
    fun provideGameDao(database: CartridgeDatabase): GameDao = database.gameDao()

    @Provides
    fun provideGameProfileDao(database: CartridgeDatabase): GameProfileDao = database.gameProfileDao()

    @Provides
    fun provideCollectionDao(database: CartridgeDatabase): CollectionDao = database.collectionDao()
}
