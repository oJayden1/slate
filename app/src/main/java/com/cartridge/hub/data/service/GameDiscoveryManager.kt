package com.cartridge.hub.data.service

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.repository.GameRepository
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

    suspend fun syncInstalledApps() = withContext(Dispatchers.IO) {
        syncMutex.withLock {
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
                val title = resolveInfo.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
                    ?: packageName
                val isDetectedGame = isGameApplication(appInfo)
                val installedAt = getFirstInstallTime(pm, packageName)
                val iconPath = cacheAppIcon(pm, packageName, resolveInfo.loadIcon(pm))

                val existing = existingGames[packageName]
                upserts += if (existing != null) {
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
            val iconPath = cacheAppIcon(pm, packageName, iconDrawable)
            val installedAt = getFirstInstallTime(pm, packageName)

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
            gameRepository.upsertGame(updated)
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

    private fun getFirstInstallTime(pm: PackageManager, packageName: String): Long {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            info.firstInstallTime
        } catch (_: PackageManager.NameNotFoundException) {
            0L
        }
    }

    private fun cacheAppIcon(
        pm: PackageManager,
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
}
