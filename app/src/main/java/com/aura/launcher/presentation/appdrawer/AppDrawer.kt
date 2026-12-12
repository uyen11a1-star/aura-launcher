package com.aura.launcher.presentation.appdrawer

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.launcher.components.AppCell
import com.aura.launcher.components.ms
import com.aura.launcher.components.verticalSwipes
import com.aura.launcher.data.*
import com.aura.launcher.theme.LocalPalette
import com.aura.launcher.theme.WallpaperTextShadow
import com.aura.launcher.theme.glass

@Composable
fun AppDrawer(
    visible: Boolean, apps: List<AppInfo>, s: Settings, icons: IconCache,
    onClose: () -> Unit, onLaunch: (AppInfo) -> Unit, onMenu: (AppInfo) -> Unit, onSettings: () -> Unit,
) {
    val p by animateFloatAsState(
        if (visible) 1f else 0f, tween(ms(300, s.animation), easing = FastOutSlowInEasing), label = "drawer",
    )
    if (p == 0f && !visible) return
    DrawerContent({ p }, apps, s, icons, onClose, onLaunch, onMenu, onSettings)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerContent(
    progress: () -> Float, apps: List<AppInfo>, s: Settings, icons: IconCache,
    onClose: () -> Unit, onLaunch: (AppInfo) -> Unit, onMenu: (AppInfo) -> Unit, onSettings: () -> Unit,
) {
    val pal = LocalPalette.current
    var query by remember { mutableStateOf("") }
    val gridState = rememberLazyGridState()
    val results = remember(apps, query) {
        if (query.isBlank()) null else {
            val q = normalizeForSearch(query.trim())
            apps.filter { it.searchKey.contains(q) }.sortedBy { if (it.searchKey.startsWith(q)) 0 else 1 }
        }
    }
    val groups = remember(apps) { apps.groupBy { it.category }.toSortedMap() }

    Column(
        Modifier.fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } }   // chặn chạm xuyên xuống Home
            .graphicsLayer { val p = progress(); alpha = p; translationY = (1f - p) * 72.dp.toPx() }
            .verticalSwipes(onUp = {}, onDown = onClose, startGate = { !gridState.canScrollBackward })
            .windowInsetsPadding(WindowInsets.systemBars).imePadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.weight(1f).height(50.dp).glass(RoundedCornerShape(25.dp)).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val c = pal.textDim
                Canvas(Modifier.size(18.dp)) {
                    val w = size.width
                    drawCircle(c, radius = w * 0.34f, center = Offset(w * 0.4f, w * 0.4f), style = Stroke(2.dp.toPx()))
                    drawLine(c, Offset(w * 0.66f, w * 0.66f), Offset(w * 0.94f, w * 0.94f), 2.dp.toPx(), StrokeCap.Round)
                }
                BasicTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    textStyle = TextStyle(color = pal.text, fontSize = 16.sp),
                    cursorBrush = SolidColor(pal.text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { results?.firstOrNull()?.let(onLaunch) }),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text("Tìm ứng dụng", color = pal.textDim, fontSize = 16.sp)
                            inner()
                        }
                    },
                )
            }
            Box(Modifier.height(50.dp).glass(RoundedCornerShape(25.dp)).clickable(onClick = onSettings).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text("Cài đặt", color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        LazyVerticalGrid(
            GridCells.Fixed(s.columns), Modifier.fillMaxSize(), gridState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (results != null) {
                items(results, key = { it.key }) { app -> Cell(app, s, icons, onLaunch, onMenu) }
                if (results.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("Không tìm thấy ứng dụng", color = Color.White.copy(0.7f), fontSize = 15.sp, modifier = Modifier.padding(24.dp))
                }
            } else {
                groups.forEach { (cat, list) ->
                    item(key = "h_${cat.name}", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            cat.title, color = Color.White.copy(0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp, style = TextStyle(shadow = WallpaperTextShadow),
                            modifier = Modifier.padding(start = 10.dp, top = 14.dp, bottom = 4.dp),
                        )
                    }
                    items(list, key = { it.key }) { app -> Cell(app, s, icons, onLaunch, onMenu) }
                }
            }
        }
    }
}

@Composable
private fun Cell(app: AppInfo, s: Settings, icons: IconCache, onLaunch: (AppInfo) -> Unit, onMenu: (AppInfo) -> Unit) {
    AppCell(app, s.iconDp, s.showLabels, icons, { onLaunch(app) }, { onMenu(app) }, Modifier.padding(vertical = 10.dp))
}
