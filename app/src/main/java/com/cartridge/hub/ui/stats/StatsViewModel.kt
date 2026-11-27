package com.cartridge.hub.ui.stats

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartridge.hub.domain.model.DailyPlaytime
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.repository.GameRepository
import com.cartridge.hub.domain.repository.PlaytimeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class StatsTimeframe(val label: String) {
    THIS_WEEK("This Week"),
    ALL_TIME("All Time")
}

@Immutable
data class StatsUiState(
    val hasUsageStatsPermission: Boolean = false,
    val timeframe: StatsTimeframe = StatsTimeframe.THIS_WEEK,
    val weeklyTotalPlaytimeMs: Long = 0L,
    val allTimeTotalPlaytimeMs: Long = 0L,
    val dailyHistory: List<DailyPlaytime> = emptyList(),
    val perGameWeeklyPlaytimeMs: Map<String, Long> = emptyMap(),
    val allTimeTopGames: List<Game> = emptyList(),
    val weeklyTopGames: List<Game> = emptyList(),
    val isLoading: Boolean = false
) {
    val displayedTotalPlaytimeMs: Long
        get() = when (timeframe) {
            StatsTimeframe.THIS_WEEK -> weeklyTotalPlaytimeMs
            StatsTimeframe.ALL_TIME -> allTimeTotalPlaytimeMs
        }

    val displayedGames: List<Game>
        get() = when (timeframe) {
            StatsTimeframe.THIS_WEEK -> weeklyTopGames
            StatsTimeframe.ALL_TIME -> allTimeTopGames
        }
}

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val playtimeRepository: PlaytimeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init {
        refreshStats()
    }

    fun setTimeframe(timeframe: StatsTimeframe) {
        _uiState.value = _uiState.value.copy(timeframe = timeframe)
    }

    fun refreshStats() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val visibleGames = gameRepository.observeVisibleGames().first()
            val trackedPackages = visibleGames.map { it.packageName }.toSet()
            val summary = playtimeRepository.syncAndGetPlaytimeSummary(trackedPackages)

            val updatedGames = gameRepository.observeVisibleGames().first()
            val allTimeSorted = updatedGames.sortedByDescending { it.totalPlaytimeMs }
            val weeklySorted = updatedGames.sortedByDescending {
                summary.perGameWeeklyPlaytimeMs[it.packageName] ?: 0L
            }

            _uiState.value = _uiState.value.copy(
                hasUsageStatsPermission = summary.hasPermission,
                weeklyTotalPlaytimeMs = summary.dailyHistory.sumOf { it.totalPlaytimeMs },
                allTimeTotalPlaytimeMs = summary.totalPlaytimeMs,
                dailyHistory = summary.dailyHistory,
                perGameWeeklyPlaytimeMs = summary.perGameWeeklyPlaytimeMs,
                allTimeTopGames = allTimeSorted,
                weeklyTopGames = weeklySorted,
                isLoading = false
            )
        }
    }
}
