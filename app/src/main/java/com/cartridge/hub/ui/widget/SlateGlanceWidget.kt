package com.cartridge.hub.ui.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.cartridge.hub.MainActivity
import com.cartridge.hub.R
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.domain.repository.GameRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SlateWidgetEntryPoint {
    fun gameRepository(): GameRepository
}

class SlateGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            SlateWidgetEntryPoint::class.java
        )
        val games = withContext(Dispatchers.IO) {
            entryPoint.gameRepository().getTopWidgetGames(limit = 4)
        }
        val bitmaps = withContext(Dispatchers.IO) {
            games.mapNotNull { game ->
                val path = game.customCoverPath ?: game.iconPath
                val bmp = decodeScaledBitmap(path, maxPx = 144)
                if (bmp != null) game.packageName to bmp else null
            }.toMap()
        }

        provideContent {
            WidgetContent(
                context = context,
                games = games,
                bitmaps = bitmaps
            )
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        games: List<Game>,
        bitmaps: Map<String, Bitmap>
    ) {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(0xFF000000)))
                .cornerRadius(22.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity(openAppIntent))
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Slate",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF9AD8D4)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "Quick Launch",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF8B949E)),
                        fontSize = 11.sp
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            if (games.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ColorProvider(Color(0xFF0D1117)))
                        .cornerRadius(14.dp)
                        .clickable(actionStartActivity(openAppIntent))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No games discovered yet — tap to open Slate",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF9CA3AF)),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    games.forEachIndexed { index, game ->
                        if (index > 0) {
                            Spacer(modifier = GlanceModifier.width(8.dp))
                        }
                        val launchIntent = Intent(context, WidgetLaunchActivity::class.java).apply {
                            putExtra(WidgetLaunchActivity.EXTRA_PACKAGE_NAME, game.packageName)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        Column(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .background(ColorProvider(Color(0xFF0E1218)))
                                .cornerRadius(14.dp)
                                .clickable(actionStartActivity(launchIntent))
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val bmp = bitmaps[game.packageName]
                            Image(
                                provider = if (bmp != null) {
                                    ImageProvider(bmp)
                                } else {
                                    ImageProvider(R.mipmap.ic_launcher)
                                },
                                contentDescription = game.displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = GlanceModifier
                                    .size(44.dp)
                                    .cornerRadius(12.dp)
                            )
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            Text(
                                text = game.displayTitle,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFFE6EDF3)),
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun decodeScaledBitmap(path: String?, maxPx: Int): Bitmap? {
        if (path == null) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            if (raw.width <= maxPx && raw.height <= maxPx) {
                raw
            } else {
                val ratio = minOf(maxPx.toFloat() / raw.width, maxPx.toFloat() / raw.height)
                val w = (raw.width * ratio).toInt().coerceAtLeast(1)
                val h = (raw.height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(raw, w, h, true).also {
                    if (it !== raw) raw.recycle()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            runCatching {
                SlateGlanceWidget().updateAll(context.applicationContext)
            }
        }
    }
}
