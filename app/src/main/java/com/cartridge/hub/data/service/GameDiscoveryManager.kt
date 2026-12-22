package com.cartridge.hub.data.service

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.repository.GameRepository
import com.cartridge.hub.ui.components.AppBitmapCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameDiscoveryManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameRepository: GameRepository,
    private val coverArtManager: CoverArtManager
) {
    private val syncMutex = Mutex()
    private val iconsDir: File by lazy {
        File(context.filesDir, "icons").apply { mkdirs() }
    }

    @Volatile
    private var lastSyncMs: Long = NO_SYNC_YET

    private val monotonicMs: () -> Long = { System.nanoTime() / 1_000_000L }

    suspend fun syncInstalledApps(force: Boolean = false) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val nowMs = monotonicMs()
            if (!shouldRunSync(lastSyncMs = lastSyncMs, nowMs = nowMs, cooldownMs = SYNC_COOLDOWN_MS, force = force)) {
                return@withLock
            }

            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }

            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }

            val existingGames = gameRepository.observeAllGames().first()
                .associateBy { it.packageName }

            val installedPackages = mutableSetOf<String>()
            val upserts = mutableListOf<Game>()

            for (resolveInfo in resolveInfos) {
                val activityInfo = resolveInfo.activityInfo ?: continue
                val packageName = activityInfo.packageName ?: continue
                if (packageName == context.packageName) continue
                if (!installedPackages.add(packageName)) continue

                val appInfo = activityInfo.applicationInfo
                val existing = existingGames[packageName]
                val title = resolveInfo.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
                    ?: packageName
                val isDetectedGame = isGameApplication(appInfo)
                val packageInfo = getPackageInfoOrNull(pm, packageName)
                val installedAt = packageInfo?.firstInstallTime ?: 0L
                val lastUpdateTime = packageInfo?.lastUpdateTime ?: 0L

                val iconFile = File(iconsDir, "$packageName.png")
                val iconPath = if (isIconCacheFresh(iconFile, lastUpdateTime)) {
                    iconFile.absolutePath
                } else {
                    cacheAppIcon(packageName, resolveInfo.loadIcon(pm))
                }

                val updated = if (existing != null) {
                    existing.copy(
                        title = title,
                        iconPath = iconPath ?: existing.iconPath,
                        isDetectedGame = isDetectedGame,
                        installedAt = if (existing.installedAt > 0L) existing.installedAt else installedAt
                    )
                } else {
                    Game(
                        packageName = packageName,
                        title = title,
                        iconPath = iconPath,
                        isDetectedGame = isDetectedGame,
                        installedAt = installedAt
                    )
                }

                if (existing == null || updated != existing) {
                    upserts += updated
                }
            }

            if (upserts.isNotEmpty()) {
                gameRepository.upsertGames(upserts)
            }

            // Remove packages that are no longer installed
            for (pkg in existingGames.keys) {
                if (pkg !in installedPackages) {
                    gameRepository.deleteByPackageName(pkg)
                    deleteCachedIcon(pkg)
                    coverArtManager.deleteCoverFile(pkg)
                }
            }

            lastSyncMs = monotonicMs()
        }
    }

    suspend fun handlePackageAddedOrReplaced(packageName: String) = withContext(Dispatchers.IO) {
        if (packageName == context.packageName) return@withContext
        syncMutex.withLock {
            val pm = context.packageManager
            val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return@withLock

            val appInfo = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(packageName, 0)
                }
            } catch (_: PackageManager.NameNotFoundException) {
                return@withLock
            }

            val title = pm.getApplicationLabel(appInfo).toString().takeIf { it.isNotBlank() }
                ?: packageName
            val isDetectedGame = isGameApplication(appInfo)
            val iconDrawable = try {
                pm.getActivityIcon(launchIntent)
            } catch (_: PackageManager.NameNotFoundException) {
                pm.getApplicationIcon(appInfo)
            }
            val iconPath = cacheAppIcon(packageName, iconDrawable)
            val installedAt = getPackageInfoOrNull(pm, packageName)?.firstInstallTime ?: 0L

            val existing = gameRepository.getGame(packageName)
            val updated = if (existing != null) {
                existing.copy(
                    title = title,
                    iconPath = iconPath ?: existing.iconPath,
                    isDetectedGame = isDetectedGame,
                    installedAt = if (existing.installedAt > 0L) existing.installedAt else installedAt
                )
            } else {
                Game(
                    packageName = packageName,
                    title = title,
                    iconPath = iconPath,
                    isDetectedGame = isDetectedGame,
                    installedAt = installedAt
                )
            }
            if (existing == null || updated != existing) {
                gameRepository.upsertGame(updated)
            }
        }
    }

    suspend fun handlePackageRemoved(packageName: String) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            gameRepository.deleteByPackageName(packageName)
            deleteCachedIcon(packageName)
            coverArtManager.deleteCoverFile(packageName)
        }
    }

    private fun isGameApplication(appInfo: ApplicationInfo): Boolean {
        if (appInfo.category == ApplicationInfo.CATEGORY_GAME) {
            return true
        }
        @Suppress("DEPRECATION")
        return (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
    }

    private fun getPackageInfoOrNull(pm: PackageManager, packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    private fun cacheAppIcon(
        packageName: String,
        drawable: Drawable?
    ): String? {
        val targetDrawable = drawable ?: return null
        val iconFile = File(iconsDir, "$packageName.png")
        return try {
            val bitmap = drawableToBitmap(targetDrawable, maxSizePx = 192)
            FileOutputStream(iconFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            AppBitmapCache.invalidatePath(iconFile.absolutePath)
            iconFile.absolutePath
        } catch (_: Exception) {
            if (iconFile.exists()) iconFile.absolutePath else null
        }
    }

    private fun deleteCachedIcon(packageName: String) {
        val iconFile = File(iconsDir, "$packageName.png")
        if (iconFile.exists()) {
            iconFile.delete()
        }
        AppBitmapCache.invalidatePath(iconFile.absolutePath)
    }

    private fun drawableToBitmap(drawable: Drawable, maxSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width <= maxSizePx && bmp.height <= maxSizePx) {
                return bmp
            }
            return Bitmap.createScaledBitmap(bmp, maxSizePx, maxSizePx, true)
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        internal const val SYNC_COOLDOWN_MS = 15_000L
        internal const val NO_SYNC_YET = Long.MIN_VALUE

        internal fun shouldRunSync(
            lastSyncMs: Long,
            nowMs: Long,
            cooldownMs: Long = SYNC_COOLDOWN_MS,
            force: Boolean = false
        ): Boolean {
            if (force || lastSyncMs == NO_SYNC_YET) return true
            return (nowMs - lastSyncMs) >= cooldownMs
        }

        internal fun isIconCacheFresh(iconFile: File, lastUpdateTime: Long): Boolean {
            if (!iconFile.exists() || iconFile.length() <= 0L) return false
            return lastUpdateTime <= 0L || iconFile.lastModified() >= lastUpdateTime
        }
    }
}
