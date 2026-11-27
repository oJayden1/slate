package com.cartridge.hub.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class GameCollection(
    val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)
