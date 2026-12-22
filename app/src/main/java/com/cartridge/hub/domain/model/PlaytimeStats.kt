package com.cartridge.hub.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class DailyPlaytime(
    val date: LocalDate,
    val totalPlaytimeMs: Long
)

@Immutable
data class PlaytimeSummary(
    val hasPermission: Boolean,
    val totalPlaytimeMs: Long = 0L,
    val dailyHistory: List<DailyPlaytime> = emptyList(),
    val perGamePlaytimeMs: Map<String, Long> = emptyMap(),
    val perGameWeeklyPlaytimeMs: Map<String, Long> = emptyMap(),
    val perGameLastPlayed: Map<String, Long> = emptyMap()
)

data class PlaytimeStatsUpdate(
    val packageName: String,
    val totalPlaytimeMs: Long,
    val lastPlayedAt: Long?
)

