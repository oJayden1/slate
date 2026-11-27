package com.cartridge.hub.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.cartridge.hub.data.local.dao.CollectionDao
import com.cartridge.hub.data.local.dao.GameDao
import com.cartridge.hub.data.local.dao.GameProfileDao
import com.cartridge.hub.data.local.entity.CollectionEntity
import com.cartridge.hub.data.local.entity.GameCollectionCrossRef
import com.cartridge.hub.data.local.entity.GameEntity
import com.cartridge.hub.data.local.entity.GameProfileEntity

@Database(
    entities = [
        GameEntity::class,
        GameProfileEntity::class,
        CollectionEntity::class,
        GameCollectionCrossRef::class
    ],
    version = 3,
    exportSchema = true
)
abstract class CartridgeDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun gameProfileDao(): GameProfileDao
    abstract fun collectionDao(): CollectionDao
}
