package com.cartridge.hub.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.cartridge.hub.domain.model.Game

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey
    val packageName: String,
    val title: String,
    val customTitle: String? = null,
    val iconPath: String? = null,
    val customCoverPath: String? = null,
    val isDetectedGame: Boolean = false,
    val isManuallyAdded: Boolean = false,
    val isHidden: Boolean = false,
    val isFavorite: Boolean = false,
    val totalPlaytimeMs: Long = 0L,
    val lastPlayedAt: Long? = null,
    val installedAt: Long = 0L
)

fun GameEntity.toDomain(): Game = Game(
    packageName = packageName,
    title = title,
    customTitle = customTitle,
    iconPath = iconPath,
    customCoverPath = customCoverPath,
    isDetectedGame = isDetectedGame,
    isManuallyAdded = isManuallyAdded,
    isHidden = isHidden,
    isFavorite = isFavorite,
    totalPlaytimeMs = totalPlaytimeMs,
    lastPlayedAt = lastPlayedAt,
    installedAt = installedAt
)

fun Game.toEntity(): GameEntity = GameEntity(
    packageName = packageName,
    title = title,
    customTitle = customTitle,
    iconPath = iconPath,
    customCoverPath = customCoverPath,
    isDetectedGame = isDetectedGame,
    isManuallyAdded = isManuallyAdded,
    isHidden = isHidden,
    isFavorite = isFavorite,
    totalPlaytimeMs = totalPlaytimeMs,
    lastPlayedAt = lastPlayedAt,
    installedAt = installedAt
)
