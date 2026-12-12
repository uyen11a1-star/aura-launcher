package com.aura.launcher.presentation.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.launcher.components.AppCell
import com.aura.launcher.components.verticalSwipes
import com.aura.launcher.data.AppInfo
import com.aura.launcher.data.IconCache
import com.aura.launcher.presentation.UiState
import com.aura.launcher.presentation.widgets.ClockHeader
import com.aura.launcher.presentation.widgets.WeekWidget
import com.aura.launcher.presentation.widgets.WidgetRow
import com.aura.launcher.presentation.widgets.rememberNow
import com.aura.launcher.theme.LocalPalette
import com.aura.launcher.theme.glass
import kotlinx.coroutines.flow.Flow

@Immutable
class HomeActions(
    val launch: (AppInfo) -> Unit, val menu: (AppInfo) -> Unit,
    val drawer: () -> Unit, val shade: () -> Unit, val settings: () -> Unit, val setDefault: () -> Unit,
)

/** Trang 0 = "Hôm nay" (đồng hồ + widget). Trang 1.. = lưới ứng dụng, vuốt ngang để chuyển. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(ui: UiState, icons: IconCache, actions: HomeActions, homeEvents: Flow<Unit>, showDefaultPrompt: Boolean) {
    val s = ui.settings
    val now by rememberNow()
    Box(
        Modifier.fillMaxSize()
            .drawBehind {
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
                val cellH = s.iconDp.dp + (if (s.showLabels) 22.dp else 0.dp) + 34.dp   // thoáng hơn bản đầu
                val cols = s.columns
                val perPage = (((maxHeight - 36.dp) / cellH).toInt().coerceAtLeast(1)) * cols
                val appPages = remember(ui.home, perPage) { ui.home.chunked(perPage).ifEmpty { listOf(emptyList()) } }
                val pager = rememberPagerState(initialPage = 1, pageCount = { appPages.size + 1 })
                LaunchedEffect(Unit) { homeEvents.collect { pager.animateScrollToPage(1) } }

                HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                    if (page == 0) TodayPage(now, s.twelveHour, showDefaultPrompt, actions)
                    else Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 28.dp)) {
                        appPages[page - 1].chunked(cols).forEach { row ->
                            Row(Modifier.fillMaxWidth().height(cellH)) {
                                row.forEach { app ->
                                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                                        AppCell(app, s.iconDp, s.showLabels, icons, { actions.launch(app) }, { actions.menu(app) })
                                    }
                                }
                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                PageDots(pager.currentPage, pager.pageCount, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
            }
            SearchPill(actions.drawer)
            Dock(ui.dock, s.iconDp, icons, actions)
        }
    }
}

@Composable
private fun TodayPage(now: java.time.LocalDateTime, twelve: Boolean, showDefaultPrompt: Boolean, actions: HomeActions) {
    val p = LocalPalette.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(top = 28.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ClockHeader(now, twelve, actions.settings)
        Spacer(Modifier.height(10.dp))
        WidgetRow(now)
        WeekWidget(now, Modifier.fillMaxWidth())
        if (showDefaultPrompt) {
            Column(
                Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).clickable(onClick = actions.setDefault).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Đặt AURA làm màn hình chính", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Chạm để AURA tự mở mỗi khi bấm nút Home.", color = p.textDim, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.glass(RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(horizontal = 26.dp, vertical = 8.dp),
        ) { Text("Tìm kiếm", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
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
