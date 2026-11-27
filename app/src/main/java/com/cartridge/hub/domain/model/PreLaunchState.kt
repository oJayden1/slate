package com.cartridge.hub.domain.model

data class PreLaunchState(
    val activeGamePackage: String,
    val originalInterruptionFilter: Int? = null,
    val originalMediaVolume: Int? = null,
    val originalBrightnessMode: Int? = null,
    val originalBrightness: Int? = null,
    val capturedAt: Long = System.currentTimeMillis()
)
