package com.cartridge.hub.ui.components

import androidx.compose.ui.graphics.ImageBitmap
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import java.lang.reflect.Proxy

class AppBitmapCacheTest {

    @Before
    fun setUp() {
        AppBitmapCache.resetForTesting(maxBytesOverride = 100L)
    }

    @After
    fun tearDown() {
        AppBitmapCache.resetForTesting()
    }

    @Test
    fun evictsLeastRecentlyUsedEntriesWhenByteBudgetExceeded() {
        val b1 = fakeBitmap()
        val b2 = fakeBitmap()
        val b3 = fakeBitmap()

        val k1 = AppBitmapCache.buildKey("/icons/a.png", 192, 0)
        val k2 = AppBitmapCache.buildKey("/icons/b.png", 192, 0)
        val k3 = AppBitmapCache.buildKey("/icons/c.png", 192, 0)

        AppBitmapCache.putWithSize(k1, b1, 40L)
        AppBitmapCache.putWithSize(k2, b2, 40L)
        // Touch k1 so k2 becomes least recently used
        assertSame(b1, AppBitmapCache.get(k1))

        AppBitmapCache.putWithSize(k3, b3, 40L)

        assertNull(AppBitmapCache.get(k2))
        assertNotNull(AppBitmapCache.get(k1))
        assertNotNull(AppBitmapCache.get(k3))
        assertEquals(80L, AppBitmapCache.currentSizeBytes())
        assertEquals(2, AppBitmapCache.entryCount())
    }

    @Test
    fun skipsOversizedEntryWithoutCorruptingBudget() {
        val b1 = fakeBitmap()
        val huge = fakeBitmap()
        val k1 = AppBitmapCache.buildKey("/icons/small.png", 192, 0)
        val kHuge = AppBitmapCache.buildKey("/covers/huge.jpg", 384, 0)

        AppBitmapCache.putWithSize(k1, b1, 50L)
        AppBitmapCache.putWithSize(kHuge, huge, 150L)

        assertSame(b1, AppBitmapCache.get(k1))
        assertNull(AppBitmapCache.get(kHuge))
        assertEquals(50L, AppBitmapCache.currentSizeBytes())
    }

    @Test
    fun invalidatePathRemovesOnlyExactPathVariantsAndBumpsRevision() {
        val targetSmall = fakeBitmap()
        val targetLarge = fakeBitmap()
        val similarPrefix = fakeBitmap()

        val targetPath = "/covers/com.game.jpg"
        val similarPath = "/covers/com.game.jpg.bak"

        val kTargetSmall = AppBitmapCache.buildKey(targetPath, 192, 0)
        val kTargetLarge = AppBitmapCache.buildKey(targetPath, 384, 0)
        val kSimilar = AppBitmapCache.buildKey(similarPath, 192, 0)

        AppBitmapCache.putWithSize(kTargetSmall, targetSmall, 20L)
        AppBitmapCache.putWithSize(kTargetLarge, targetLarge, 20L)
        AppBitmapCache.putWithSize(kSimilar, similarPrefix, 20L)

        assertEquals(0, AppBitmapCache.revisionFor(targetPath))
        AppBitmapCache.invalidatePath(targetPath)

        assertNull(AppBitmapCache.get(kTargetSmall))
        assertNull(AppBitmapCache.get(kTargetLarge))
        assertSame(similarPrefix, AppBitmapCache.get(kSimilar))
        assertEquals(1, AppBitmapCache.revisionFor(targetPath))
        assertEquals(0, AppBitmapCache.revisionFor(similarPath))
        assertEquals(20L, AppBitmapCache.currentSizeBytes())
    }

    private fun fakeBitmap(): ImageBitmap {
        return Proxy.newProxyInstance(
            ImageBitmap::class.java.classLoader,
            arrayOf(ImageBitmap::class.java)
        ) { proxy, method, args ->
            when (method.name) {
                "equals" -> proxy === args?.firstOrNull()
                "hashCode" -> System.identityHashCode(proxy)
                "toString" -> "FakeImageBitmap@${System.identityHashCode(proxy)}"
                else -> error("Unexpected call: ${method.name}")
            }
        } as ImageBitmap
    }
}
