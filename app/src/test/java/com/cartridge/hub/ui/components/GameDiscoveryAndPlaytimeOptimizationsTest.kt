package com.cartridge.hub.ui.components

import com.cartridge.hub.data.repository.PlaytimeRepositoryImpl
import com.cartridge.hub.data.service.GameDiscoveryManager
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.model.PlaytimeStatsUpdate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GameDiscoveryAndPlaytimeOptimizationsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun shouldRunSyncRespectsCooldownAndForceFlag() {
        assertTrue(
            GameDiscoveryManager.shouldRunSync(
                lastSyncMs = GameDiscoveryManager.NO_SYNC_YET,
                nowMs = 100L
            )
        )
        assertFalse(
            GameDiscoveryManager.shouldRunSync(
                lastSyncMs = 10_000L,
                nowMs = 24_999L,
                cooldownMs = 15_000L
            )
        )
        assertTrue(
            GameDiscoveryManager.shouldRunSync(
                lastSyncMs = 10_000L,
                nowMs = 25_000L,
                cooldownMs = 15_000L
            )
        )
        assertTrue(
            GameDiscoveryManager.shouldRunSync(
                lastSyncMs = 10_000L,
                nowMs = 10_500L,
                cooldownMs = 15_000L,
                force = true
            )
        )
    }

    @Test
    fun isIconCacheFreshChecksExistenceSizeAndLastUpdateTime() {
        val missing = File(tempFolder.root, "missing.png")
        assertFalse(GameDiscoveryManager.isIconCacheFresh(missing, lastUpdateTime = 1_000L))

        val empty = tempFolder.newFile("empty.png")
        assertFalse(GameDiscoveryManager.isIconCacheFresh(empty, lastUpdateTime = 1_000L))

        val cached = tempFolder.newFile("game.png").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
            setLastModified(5_000L)
        }
        assertTrue(GameDiscoveryManager.isIconCacheFresh(cached, lastUpdateTime = 4_000L))
        assertTrue(GameDiscoveryManager.isIconCacheFresh(cached, lastUpdateTime = 5_000L))
        assertTrue(GameDiscoveryManager.isIconCacheFresh(cached, lastUpdateTime = 0L))
        assertFalse(GameDiscoveryManager.isIconCacheFresh(cached, lastUpdateTime = 6_000L))
    }

    @Test
    fun computeChangedPlaytimeUpdatesSkipsUnchangedRows() {
        val existing = mapOf(
            "com.unchanged" to Game(
                packageName = "com.unchanged",
                title = "Unchanged",
                totalPlaytimeMs = 1_000L,
                lastPlayedAt = 500L
            ),
            "com.changed" to Game(
                packageName = "com.changed",
                title = "Changed",
                totalPlaytimeMs = 1_000L,
                lastPlayedAt = 500L
            )
        )
        val aggregated = mapOf(
            "com.unchanged" to (1_000L to 500L),
            "com.changed" to (2_500L to 900L),
            "com.new" to (300L to 100L)
        )

        val updates = PlaytimeRepositoryImpl.computeChangedPlaytimeUpdates(existing, aggregated)

        assertEquals(
            listOf(
                PlaytimeStatsUpdate("com.changed", 2_500L, 900L),
                PlaytimeStatsUpdate("com.new", 300L, 100L)
            ),
            updates
        )
    }
}
