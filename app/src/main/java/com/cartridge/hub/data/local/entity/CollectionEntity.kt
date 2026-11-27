package com.cartridge.hub.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cartridge.hub.domain.model.GameCollection

@Entity(
    tableName = "collections",
    indices = [Index(value = ["name"], unique = true)]
)
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

fun CollectionEntity.toDomain(): GameCollection = GameCollection(
    id = id,
    name = name,
    createdAt = createdAt
)
