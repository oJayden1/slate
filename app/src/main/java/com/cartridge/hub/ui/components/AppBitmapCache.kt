package com.cartridge.hub.ui.components

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig

/**
 * Byte-bounded in-memory cache for decoded local icon and cover bitmaps.
 *
 * Uses a pure-JVM synchronized LRU map so cache logic and prefix invalidation
 * behave identically on Android and in unit tests, and exposes per-path
 * snapshot revisions so Compose reloads updated files without main-thread
 * filesystem stat() calls.
 */
object AppBitmapCache {
    private const val MIN_CACHE_BYTES = 4L * 1024L * 1024L
    private const val MAX_CACHE_BYTES = 24L * 1024L * 1024L
    private const val KEY_DELIMITER = '|'

    private data class CacheEntry(
        val bitmap: ImageBitmap,
        val sizeBytes: Long
    )

    private val lock = Any()
    private val defaultMaxBytes: Long = (Runtime.getRuntime().maxMemory() / 8L)
        .coerceIn(MIN_CACHE_BYTES, MAX_CACHE_BYTES)

    private var maxBytes: Long = defaultMaxBytes
    private var currentBytes: Long = 0L

    private val lruMap = LinkedHashMap<String, CacheEntry>(64, 0.75f, true)
    private val revisions = mutableStateMapOf<String, Int>()

    fun buildKey(path: String, maxDecodePx: Int, revision: Int): String =
        "$path$KEY_DELIMITER$maxDecodePx$KEY_DELIMITER$revision"

    /**
     * Compose-observable revision counter for [path].
     * Changes only when [invalidatePath] is called for that exact path.
     */
    fun revisionFor(path: String): Int = revisions[path] ?: 0

    fun get(key: String): ImageBitmap? = synchronized(lock) {
        lruMap[key]?.bitmap
    }

    fun put(key: String, bitmap: ImageBitmap) {
        val entryBytes = estimateByteSize(bitmap)
        putWithSize(key, bitmap, entryBytes)
    }

    internal fun putWithSize(key: String, bitmap: ImageBitmap, entryBytes: Long) {
        synchronized(lock) {
            if (entryBytes <= 0L || entryBytes > maxBytes) {
                lruMap.remove(key)?.let { currentBytes -= it.sizeBytes }
                return
            }
            val previous = lruMap.put(key, CacheEntry(bitmap, entryBytes))
            if (previous != null) {
                currentBytes -= previous.sizeBytes
            }
            currentBytes += entryBytes
            trimToSizeLocked()
        }
    }

    fun invalidatePath(path: String) {
        val prefix = "$path$KEY_DELIMITER"
        synchronized(lock) {
            val iterator = lruMap.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (entry.key.startsWith(prefix)) {
                    currentBytes -= entry.value.sizeBytes
                    iterator.remove()
                }
            }
            val nextRevision = (revisions[path] ?: 0) + 1
            Snapshot.withMutableSnapshot {
                revisions[path] = nextRevision
            }
        }
    }

    internal fun currentSizeBytes(): Long = synchronized(lock) { currentBytes }

    internal fun entryCount(): Int = synchronized(lock) { lruMap.size }

    internal fun resetForTesting(maxBytesOverride: Long = defaultMaxBytes) {
        synchronized(lock) {
            lruMap.clear()
            currentBytes = 0L
            maxBytes = maxBytesOverride
            Snapshot.withMutableSnapshot {
                revisions.clear()
            }
        }
    }

    private fun trimToSizeLocked() {
        val iterator = lruMap.entries.iterator()
        while (currentBytes > maxBytes && iterator.hasNext()) {
            val eldest = iterator.next()
            currentBytes -= eldest.value.sizeBytes
            iterator.remove()
        }
    }

    private fun estimateByteSize(bitmap: ImageBitmap): Long {
        val bytesPerPixel = when (bitmap.config) {
            ImageBitmapConfig.Alpha8 -> 1L
            ImageBitmapConfig.Rgb565 -> 2L
            ImageBitmapConfig.F16 -> 8L
            else -> 4L
        }
        return (bitmap.width.toLong() * bitmap.height.toLong() * bytesPerPixel).coerceAtLeast(1L)
    }
}
