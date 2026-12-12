package com.aura.launcher.presentation.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aura.launcher.components.AppCell
import com.aura.launcher.components.verticalSwipes
import com.aura.launcher.data.AppInfo
import com.aura.launcher.data.IconCache
import com.aura.launcher.presentation.UiState
import com.aura.launcher.presentation.widgets.ClockHeader
import com.aura.launcher.presentation.widgets.WidgetRow
import com.aura.launcher.presentation.widgets.rememberNow
import com.aura.launcher.theme.glass
import kotlinx.coroutines.flow.Flow

@Immutable
class HomeActions(
    val launch: (AppInfo) -> Unit, val menu: (AppInfo) -> Unit,
    val drawer: () -> Unit, val shade: () -> Unit, val settings: () -> Unit,
)

private val HeaderHeight = 292.dp

private fun paginate(list: List<AppInfo>, first: Int, rest: Int): List<List<AppInfo>> {
    val out = mutableListOf<List<AppInfo>>(list.take(first))
    var i = first.coerceAtMost(list.size)
    while (i < list.size) { out.add(list.subList(i, minOf(list.size, i + rest))); i += rest }
    return out
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(ui: UiState, icons: IconCache, actions: HomeActions, homeEvents: Flow<Unit>) {
    val s = ui.settings
    val now by rememberNow()
    Box(
        Modifier.fillMaxSize()
            .drawBehind {   // lớp phủ rất nhẹ ở đỉnh/đáy để chữ + dock luôn dễ đọc trên mọi wallpaper
                drawRect(Brush.verticalGradient(
                    0f to Color(if (s.dark) 0x4D000000 else 0x1F000000), 0.3f to Color.Transparent,
                    0.72f to Color.Transparent, 1f to Color(if (s.dark) 0x59000000 else 0x26000000),
                ))
            }
            .verticalSwipes(onUp = actions.drawer, onDown = actions.shade)
            .windowInsetsPadding(WindowInsets.systemBars),
    ) {
        Column(Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val cellH = s.iconDp.dp + (if (s.showLabels) 22.dp else 0.dp) + 24.dp
                val cols = s.columns
                val rows0 = ((maxHeight - HeaderHeight) / cellH).toInt().coerceAtLeast(0)
                val rowsN = ((maxHeight - 12.dp) / cellH).toInt().coerceAtLeast(1)
                val pages = remember(ui.home, rows0, rowsN, cols) { paginate(ui.home, rows0 * cols, rowsN * cols) }
                val pager = rememberPagerState(pageCount = { pages.size })
                LaunchedEffect(Unit) { homeEvents.collect { pager.animateScrollToPage(0) } }

                HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                        if (page == 0) {
                            ClockHeader(now, s.twelveHour, actions.settings)
                            Spacer(Modifier.height(18.dp))
                            WidgetRow(now)
                            Spacer(Modifier.height(14.dp))
                        }
                        (pages.getOrNull(page) ?: emptyList()).chunked(cols).forEach { row ->
                            Row(Modifier.fillMaxWidth().height(cellH)) {
                                row.forEach { app ->
                                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                        AppCell(app, s.iconDp, s.showLabels, icons, { actions.launch(app) }, { actions.menu(app) })
                                    }
                                }
                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                PageDots(pager.currentPage, pages.size, Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
            }
            Dock(ui.dock, s.iconDp, icons, actions)
        }
    }
}

@Composable
private fun PageDots(current: Int, count: Int, modifier: Modifier) {
    if (count <= 1) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        repeat(count) { i ->
            Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White.copy(if (i == current) 0.95f else 0.38f)))
        }
    }
}

@Composable
private fun Dock(apps: List<AppInfo>, iconDp: Int, icons: IconCache, actions: HomeActions) {
    if (apps.isEmpty()) { Spacer(Modifier.height(16.dp)); return }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            .glass(RoundedCornerShape(34.dp), elevated = true).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
    ) {
        apps.forEach { app -> AppCell(app, iconDp, false, icons, { actions.launch(app) }, { actions.menu(app) }) }
    }
}
