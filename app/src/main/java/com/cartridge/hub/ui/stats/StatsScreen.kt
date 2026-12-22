package com.cartridge.hub.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cartridge.hub.domain.model.DailyPlaytime
import com.cartridge.hub.domain.model.Game
import com.cartridge.hub.ui.components.AppIconImage
import com.cartridge.hub.ui.components.OnResumeEffect
import com.cartridge.hub.ui.components.formatLastPlayed
import com.cartridge.hub.ui.components.formatPlaytime
import com.cartridge.hub.ui.components.gamepadFocusRing
import com.cartridge.hub.ui.components.hazeSourceIfAvailable
import com.cartridge.hub.ui.components.openUsageAccessSettings
import com.cartridge.hub.ui.navigation.FloatingBarScrollState
import com.cartridge.hub.ui.theme.CartridgeTheme
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    viewModel: StatsViewModel = hiltViewModel(),
    floatingBarScrollState: FloatingBarScrollState? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedDayIndex by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    OnResumeEffect {
        viewModel.refreshStats()
    }

    LaunchedEffect(
        uiState.hasUsageStatsPermission,
        listState.canScrollForward,
        listState.canScrollBackward
    ) {
        if (!uiState.hasUsageStatsPermission ||
            (!listState.canScrollForward && !listState.canScrollBackward)
        ) {
            scrollBehavior.state.heightOffset = 0f
            floatingBarScrollState?.show()
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bgColor = MaterialTheme.colorScheme.background

    val containerModifier = Modifier
        .fillMaxSize()
        .nestedScroll(scrollBehavior.nestedScrollConnection)
        .let { mod ->
            if (floatingBarScrollState != null) {
                mod.nestedScroll(floatingBarScrollState.nestedScrollConnection)
            } else {
                mod
            }
        }

    Box(modifier = containerModifier) {
        if (!uiState.hasUsageStatsPermission) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Usage Access Required",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Slate reads Android's local UsageStatsManager to show your 7-day playtime history. No data ever leaves your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { context.openUsageAccessSettings() },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Grant Usage Access")
                }
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = statusBarTop + 68.dp,
                    end = 16.dp,
                    bottom = 120.dp + navBarBottom
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSourceIfAvailable()
            ) {
                // Timeframe Segmented Filter
                item(contentType = "timeframe_filter") {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatsTimeframe.entries.forEachIndexed { index, timeframe ->
                            SegmentedButton(
                                selected = uiState.timeframe == timeframe,
                                onClick = { viewModel.setTimeframe(timeframe) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = StatsTimeframe.entries.size
                                )
                            ) {
                                Text(timeframe.label)
                            }
                        }
                    }
                }

                // Summary Card
                item(contentType = "summary_card") {
                    val summaryLabel = when (uiState.timeframe) {
                        StatsTimeframe.THIS_WEEK -> "This Week's Playtime"
                        StatsTimeframe.ALL_TIME -> "All-Time Playtime (90d)"
                    }
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = summaryLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatPlaytime(uiState.displayedTotalPlaytimeMs),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 7-Day Bar Chart
                item(contentType = "bar_chart") {
                    SevenDayBarChartCard(
                        dailyHistory = uiState.dailyHistory,
                        selectedIndex = selectedDayIndex,
                        onSelectDay = { index -> selectedDayIndex = index }
                    )
                }

                item(contentType = "section_header") {
                    Text(
                        text = "Most Played Games",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                items(
                    items = uiState.displayedGames,
                    key = { it.packageName },
                    contentType = { "game_playtime_row" }
                ) { game ->
                    val playtimeMs = when (uiState.timeframe) {
                        StatsTimeframe.THIS_WEEK ->
                            uiState.perGameWeeklyPlaytimeMs[game.packageName] ?: 0L
                        StatsTimeframe.ALL_TIME -> game.totalPlaytimeMs
                    }
                    GamePlaytimeRow(game = game, playtimeMs = playtimeMs)
                }
            }
        }

        val topBarVisible by remember(scrollBehavior) {
            derivedStateOf { scrollBehavior.state.collapsedFraction < 0.9f }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            bgColor.copy(alpha = 0.88f),
                            bgColor.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Playtime Stats",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                },
                windowInsets = WindowInsets.statusBars,
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                ),
                modifier = Modifier.focusProperties { canFocus = topBarVisible },
                actions = {
                    IconButton(
                        onClick = viewModel::refreshStats,
                        modifier = Modifier.gamepadFocusRing(CircleShape)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh stats")
                    }
                }
            )
        }
    }
}

@Composable
fun SevenDayBarChartCard(
    dailyHistory: List<DailyPlaytime>,
    selectedIndex: Int?,
    onSelectDay: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val dimmedActiveColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last 7 Days",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                val selectedDay = selectedIndex?.let { dailyHistory.getOrNull(it) }
                if (selectedDay != null) {
                    val dayName = selectedDay.date.dayOfWeek.getDisplayName(
                        TextStyle.SHORT,
                        Locale.getDefault()
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "$dayName • ${formatPlaytime(selectedDay.totalPlaytimeMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val maxMs = dailyHistory.maxOfOrNull { it.totalPlaytimeMs } ?: 0L

            if (dailyHistory.isEmpty()) {
                Text(
                    text = "No playtime data available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .pointerInput(dailyHistory.size, selectedIndex) {
                            detectTapGestures { offset ->
                                if (dailyHistory.isNotEmpty()) {
                                    val slotWidth = size.width.toFloat() / dailyHistory.size
                                    val tapped = (offset.x / slotWidth)
                                        .toInt()
                                        .coerceIn(0, dailyHistory.lastIndex)
                                    onSelectDay(if (selectedIndex == tapped) null else tapped)
                                }
                            }
                        }
                ) {
                    val count = dailyHistory.size
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                    val topCorner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    val effectiveMax = maxMs.coerceAtLeast(1L)

                    dailyHistory.forEachIndexed { index, day ->
                        val left = index * slotWidth + (slotWidth - barWidth) / 2f
                        val right = left + barWidth

                        if (day.totalPlaytimeMs <= 0L) {
                            // Subtle empty bar indicator at the baseline
                            val emptyHeight = 6.dp.toPx()
                            val path = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(left, size.height - emptyHeight, right, size.height),
                                        topLeft = topCorner,
                                        topRight = topCorner,
                                        bottomLeft = CornerRadius.Zero,
                                        bottomRight = CornerRadius.Zero
                                    )
                                )
                            }
                            drawPath(path = path, color = emptyBarColor)
                        } else {
                            val fraction = (day.totalPlaytimeMs.toFloat() / effectiveMax.toFloat())
                                .coerceIn(0f, 1f)
                            val barHeight = (size.height * fraction).coerceAtLeast(10.dp.toPx())
                            val barColor = when {
                                selectedIndex == null || selectedIndex == index -> activeColor
                                else -> dimmedActiveColor
                            }
                            val path = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(left, size.height - barHeight, right, size.height),
                                        topLeft = topCorner,
                                        topRight = topCorner,
                                        bottomLeft = CornerRadius.Zero,
                                        bottomRight = CornerRadius.Zero
                                    )
                                )
                            }
                            drawPath(path = path, color = barColor)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    dailyHistory.forEachIndexed { index, day ->
                        val isSelected = selectedIndex == index
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = day.date.dayOfWeek.getDisplayName(
                                    TextStyle.SHORT,
                                    Locale.getDefault()
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                if (maxMs == 0L) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No playtime recorded in the last 7 days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private val PlaytimeRowShape = RoundedCornerShape(14.dp)
private val PlaytimeIconShape = RoundedCornerShape(12.dp)

@Composable
private fun GamePlaytimeRow(
    game: Game,
    playtimeMs: Long
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = PlaytimeRowShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconImage(
                iconPath = game.customCoverPath ?: game.iconPath,
                contentDescription = game.displayTitle,
                modifier = Modifier.size(44.dp),
                shape = PlaytimeIconShape,
                maxDecodePx = 192
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatLastPlayed(game.lastPlayedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatPlaytime(playtimeMs),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SevenDayBarChartPreview() {
    val today = LocalDate.of(2026, 11, 25)
    val sample = listOf(
        DailyPlaytime(today.minusDays(6), 45 * 60_000L),
        DailyPlaytime(today.minusDays(5), 0L),
        DailyPlaytime(today.minusDays(4), 95 * 60_000L),
        DailyPlaytime(today.minusDays(3), 30 * 60_000L),
        DailyPlaytime(today.minusDays(2), 120 * 60_000L),
        DailyPlaytime(today.minusDays(1), 15 * 60_000L),
        DailyPlaytime(today, 65 * 60_000L)
    )
    CartridgeTheme {
        SevenDayBarChartCard(
            dailyHistory = sample,
            selectedIndex = 4,
            onSelectDay = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
