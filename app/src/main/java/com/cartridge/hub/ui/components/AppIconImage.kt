package com.cartridge.hub.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun AppIconImage(
    iconPath: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    contentScale: ContentScale = ContentScale.Crop,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    maxDecodePx: Int = 384
) {
    val cacheKey = iconPath?.let { path ->
        val revision = AppBitmapCache.revisionFor(path)
        AppBitmapCache.buildKey(path, maxDecodePx, revision)
    }

    val cachedBitmap = cacheKey?.let { AppBitmapCache.get(it) }

    val loadedBitmap = if (cachedBitmap != null || cacheKey == null || iconPath == null) {
        cachedBitmap
    } else {
        val decoded by produceState<ImageBitmap?>(
            initialValue = null,
            key1 = cacheKey
        ) {
            value = withContext(Dispatchers.IO) {
                decodeSampledBitmap(iconPath, maxDecodePx)?.also {
                    AppBitmapCache.put(cacheKey, it)
                }
            }
        }
        decoded
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        if (loadedBitmap != null) {
            Image(
                bitmap = loadedBitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            )
        }
    }
}

private fun decodeSampledBitmap(path: String, maxPx: Int): ImageBitmap? {
    val file = File(path)
    if (!file.exists()) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    var w = bounds.outWidth
    var h = bounds.outHeight
    while (w / 2 >= maxPx || h / 2 >= maxPx) {
        w /= 2
        h /= 2
        sampleSize *= 2
    }

    val lowerPath = path.lowercase(Locale.ROOT)
    val isOpaqueJpeg = lowerPath.endsWith(".jpg") || lowerPath.endsWith(".jpeg")
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = if (isOpaqueJpeg) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
}
