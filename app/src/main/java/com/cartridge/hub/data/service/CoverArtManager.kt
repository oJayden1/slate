package com.cartridge.hub.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.cartridge.hub.domain.repository.GameRepository
import com.cartridge.hub.ui.components.AppBitmapCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CoverArtManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameRepository: GameRepository
) {
    private val coversDir: File by lazy {
        File(context.filesDir, "covers").apply { mkdirs() }
    }

    suspend fun saveCustomCover(packageName: String, uri: Uri): String? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return@withContext null

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return@withContext null

        val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
        val coverFile = File(coversDir, "$packageName.jpg")

        return@withContext try {
            FileOutputStream(coverFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (scaled !== decoded) {
                decoded.recycle()
            }
            scaled.recycle()
            AppBitmapCache.invalidatePath(coverFile.absolutePath)
            gameRepository.updateCustomCoverPath(packageName, coverFile.absolutePath)
            coverFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun resetCustomCover(packageName: String) = withContext(Dispatchers.IO) {
        deleteCoverFile(packageName)
        gameRepository.updateCustomCoverPath(packageName, null)
    }

    fun deleteCoverFile(packageName: String) {
        val coverFile = File(coversDir, "$packageName.jpg")
        if (coverFile.exists()) {
            coverFile.delete()
        }
        AppBitmapCache.invalidatePath(coverFile.absolutePath)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var w = width
        var h = height
        while (w / 2 >= maxDim || h / 2 >= maxDim) {
            w /= 2
            h /= 2
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap

        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    companion object {
        private const val MAX_DIMENSION_PX = 900
    }
}
