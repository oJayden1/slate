package com.cartridge.hub.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.cartridge.hub.domain.model.GameProfile

@Entity(
    tableName = "game_profiles",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["packageName"],
            childColumns = ["packageName"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class GameProfileEntity(
    @PrimaryKey
    val packageName: String,
    val autoDndEnabled: Boolean = false,
    val autoDndOverride: Boolean? = null,
    val mediaVolumeLevel: Int? = null,
    val brightnessLevel: Int? = null
)

fun GameProfileEntity.toDomain(): GameProfile = GameProfile(
    packageName = packageName,
    autoDndEnabled = autoDndEnabled,
    autoDndOverride = autoDndOverride,
    mediaVolumeLevel = mediaVolumeLevel,
    brightnessLevel = brightnessLevel
)

fun GameProfile.toEntity(): GameProfileEntity = GameProfileEntity(
    packageName = packageName,
    autoDndEnabled = autoDndEnabled,
    autoDndOverride = autoDndOverride,
    mediaVolumeLevel = mediaVolumeLevel,
    brightnessLevel = brightnessLevel
)
