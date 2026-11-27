package com.cartridge.hub.domain.repository

import com.cartridge.hub.domain.model.PlaytimeSummary

interface PlaytimeRepository {
    fun hasUsageStatsPermission(): Boolean
    suspend fun syncAndGetPlaytimeSummary(trackedPackages: Set<String>): PlaytimeSummary
}
