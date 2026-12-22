package com.cartridge.hub.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import com.cartridge.hub.domain.model.DailyPlaytime
import com.cartridge.hub.domain.model.PlaytimeStatsUpdate
import com.cartridge.hub.domain.model.PlaytimeSummary
import com.cartridge.hub.domain.repository.GameRepository
import com.cartridge.hub.domain.repository.PlaytimeRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaytimeRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameRepository: GameRepository
) : PlaytimeRepository {

    private val usageStatsManager: UsageStatsManager? by lazy {
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    }

    override fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    override suspend fun syncLibraryPlaytime(trackedPackages: Set<String>) = withContext(Dispatchers.IO) {
        if (trackedPackages.isEmpty() || !hasUsageStatsPermission()) return@withContext
        val usm = usageStatsManager ?: return@withContext
        val now = System.currentTimeMillis()
        val ninetyDaysAgo = now - TimeUnit.DAYS.toMillis(90)
        val aggregated = usm.queryAndAggregateUsageStats(ninetyDaysAgo, now)
        val aggregatedPairs = trackedPackages.mapNotNull { pkg ->
            val stats = aggregated[pkg] ?: return@mapNotNull null
            pkg to (stats.totalTimeInForeground to stats.lastTimeUsed.takeIf { it > 0L })
        }.toMap()

        persistChangedPlaytimeStats(aggregatedPairs)
    }

    override suspend fun syncAndGetPlaytimeSummary(
        trackedPackages: Set<String>
    ): PlaytimeSummary = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) {
            return@withContext PlaytimeSummary(hasPermission = false)
        }

        val usm = usageStatsManager ?: return@withContext PlaytimeSummary(hasPermission = false)
        val now = System.currentTimeMillis()
        val ninetyDaysAgo = now - TimeUnit.DAYS.toMillis(90)

        // 1. Aggregate total playtime & last played per package over 90 days
        val aggregated = usm.queryAndAggregateUsageStats(ninetyDaysAgo, now)
        val perGamePlaytime = mutableMapOf<String, Long>()
        val perGameLastPlayed = mutableMapOf<String, Long>()
        val aggregatedPairs = mutableMapOf<String, Pair<Long, Long?>>()

        for (pkg in trackedPackages) {
            val stats = aggregated[pkg]
            if (stats != null) {
                val totalMs = stats.totalTimeInForeground
                val lastUsed = stats.lastTimeUsed.takeIf { it > 0L }
                perGamePlaytime[pkg] = totalMs
                if (lastUsed != null) {
                    perGameLastPlayed[pkg] = lastUsed
                }
                aggregatedPairs[pkg] = totalMs to lastUsed
            }
        }

        persistChangedPlaytimeStats(aggregatedPairs)

        // 2. Compute 7-day daily history using UsageEvents for accuracy across day boundaries
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val sevenDaysStartDate = today.minusDays(6)
        val sevenDaysStartMs = sevenDaysStartDate.atStartOfDay(zoneId).toInstant().toEpochMilli()

        val dailyTotals = LinkedHashMap<LocalDate, Long>(7).apply {
            for (offset in 0L..6L) {
                put(sevenDaysStartDate.plusDays(offset), 0L)
            }
        }
        val perGameWeeklyTotals = mutableMapOf<String, Long>()

        val activeSessionStart = mutableMapOf<String, Long>()
        val events = usm.queryEvents(sevenDaysStartMs, now)
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg !in trackedPackages) continue

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    activeSessionStart[pkg] = event.timeStamp
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val startMs = activeSessionStart.remove(pkg) ?: continue
                    if (event.timeStamp > startMs) {
                        val added = addSessionToDailyBuckets(startMs, event.timeStamp, zoneId, dailyTotals)
                        perGameWeeklyTotals[pkg] = (perGameWeeklyTotals[pkg] ?: 0L) + added
                    }
                }
            }
        }

        // Close any still-open session up to `now`
        for ((pkg, startMs) in activeSessionStart) {
            if (pkg in trackedPackages && now > startMs) {
                val added = addSessionToDailyBuckets(startMs, now, zoneId, dailyTotals)
                perGameWeeklyTotals[pkg] = (perGameWeeklyTotals[pkg] ?: 0L) + added
            }
        }

        val dailyHistory = dailyTotals.entries.map { (date, totalMs) ->
            DailyPlaytime(date = date, totalPlaytimeMs = totalMs)
        }

        PlaytimeSummary(
            hasPermission = true,
            totalPlaytimeMs = perGamePlaytime.values.sum(),
            dailyHistory = dailyHistory,
            perGamePlaytimeMs = perGamePlaytime,
            perGameWeeklyPlaytimeMs = perGameWeeklyTotals,
            perGameLastPlayed = perGameLastPlayed
        )
    }

    private fun addSessionToDailyBuckets(
        startMs: Long,
        endMs: Long,
        zoneId: ZoneId,
        dailyTotals: MutableMap<LocalDate, Long>
    ): Long {
        var cursor = startMs
        var totalAdded = 0L
        while (cursor < endMs) {
            val date = Instant.ofEpochMilli(cursor).atZone(zoneId).toLocalDate()
            val nextDayStartMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            val segmentEnd = minOf(endMs, nextDayStartMs)
            val duration = (segmentEnd - cursor).coerceAtLeast(0L)
            if (date in dailyTotals) {
                dailyTotals[date] = (dailyTotals[date] ?: 0L) + duration
                totalAdded += duration
            }
            cursor = segmentEnd
        }
        return totalAdded
    }

    private suspend fun persistChangedPlaytimeStats(
        aggregatedByPackage: Map<String, Pair<Long, Long?>>
    ) {
        if (aggregatedByPackage.isEmpty()) return
        val existingByPackage = gameRepository.observeVisibleGames()
            .first()
            .associateBy { it.packageName }
        val updates = computeChangedPlaytimeUpdates(
            existingByPackage = existingByPackage,
            aggregatedByPackage = aggregatedByPackage
        )
        if (updates.isNotEmpty()) {
            gameRepository.updatePlaytimeStatsBatch(updates)
        }
    }

    companion object {
        internal fun computeChangedPlaytimeUpdates(
            existingByPackage: Map<String, com.cartridge.hub.domain.model.Game>,
            aggregatedByPackage: Map<String, Pair<Long, Long?>>
        ): List<PlaytimeStatsUpdate> {
            val updates = mutableListOf<PlaytimeStatsUpdate>()
            for ((pkg, stats) in aggregatedByPackage) {
                val (totalMs, lastUsed) = stats
                val existing = existingByPackage[pkg]
                if (existing == null || existing.totalPlaytimeMs != totalMs || existing.lastPlayedAt != lastUsed) {
                    updates += PlaytimeStatsUpdate(
                        packageName = pkg,
                        totalPlaytimeMs = totalMs,
                        lastPlayedAt = lastUsed
                    )
                }
            }
            return updates
        }
    }
}
