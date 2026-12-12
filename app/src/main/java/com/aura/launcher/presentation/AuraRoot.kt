package com.aura.launcher.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aura.launcher.MainActivity
import com.aura.launcher.components.ms
import com.aura.launcher.data.AppInfo
import com.aura.launcher.presentation.appdrawer.AppDrawer
import com.aura.launcher.presentation.home.HomeActions
import com.aura.launcher.presentation.home.HomeScreen
import com.aura.launcher.presentation.settings.SettingsScreen
import com.aura.launcher.system.SystemActions
import com.aura.launcher.theme.AuraPalette
import com.aura.launcher.theme.LocalPalette
import com.aura.launcher.theme.glass

private class MenuEntry(val label: String, val danger: Boolean = false, val onClick: () -> Unit)

@Composable
fun AuraRoot(vm: LauncherViewModel, host: MainActivity) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    ui?.let { AuraContent(it, vm, host) }
}

@Composable
private fun AuraContent(ui: UiState, vm: LauncherViewModel, host: MainActivity) {
    val s = ui.settings
    val ctx = LocalContext.current
    var drawer by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<AppInfo?>(null) }
    val blurOn = remember { host.blurSupported }

    LaunchedEffect(Unit) { vm.homeEvents.collect { drawer = false; settings = false; menu = null } }
    BackHandler {
        when {
            menu != null -> menu = null
            settings -> settings = false
            drawer -> drawer = false
        }
    }

    val palette = remember(s.dark) { AuraPalette(s.dark) }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = darkColorScheme()) {
            val overlay = drawer || settings || menu != null
            val bp by animateFloatAsState(if (overlay) 1f else 0f, tween(ms(280, s.animation)), label = "overlay")
            SideEffect { host.applyBlur(bp, s.blur) }

            val launch: (AppInfo) -> Unit = { drawer = false; SystemActions.launch(ctx, it) }
            val actions = remember(vm) {
                HomeActions(
                    launch = { drawer = false; SystemActions.launch(ctx, it) },
                    menu = { menu = it }, drawer = { drawer = true },
                    shade = { SystemActions.expandNotifications(ctx) }, settings = { settings = true },
                    setDefault = { host.requestDefaultHome() },
                )
            }

            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().graphicsLayer { val k = bp; scaleX = 1f - 0.05f * k; scaleY = scaleX; alpha = 1f - 0.65f * k }) {
                    HomeScreen(ui, vm.icons, actions, vm.homeEvents, !host.defaultHome)
                }
                // Nếu máy không bật cross-window blur, dùng lớp phủ tối thay thế.
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = bp }.background(Color.Black.copy(if (blurOn) 0.16f else 0.5f)))

                AppDrawer(drawer, ui.apps, s, vm.icons, { drawer = false }, launch, { menu = it }, { settings = true })

                AnimatedVisibility(settings, enter = fadeIn(tween(ms(240, s.animation))), exit = fadeOut(tween(ms(200, s.animation)))) {
                    SettingsScreen(s, vm, blurOn, host.defaultHome, { host.requestDefaultHome() }) { settings = false }
                }

                menu?.let { app ->
                    AppMenu(app, entriesFor(app, ui, vm, ctx), s.animation) { menu = null }
                }
            }
        }
    }
}

private fun entriesFor(app: AppInfo, ui: UiState, vm: LauncherViewModel, ctx: android.content.Context): List<MenuEntry> {
    val onHome = ui.home.any { it.key == app.key }
    val inDock = ui.dock.any { it.key == app.key }
    return buildList {
        if (onHome) {
            add(MenuEntry("Dời lên trước") { vm.moveHome(app, -1) })
            add(MenuEntry("Dời ra sau") { vm.moveHome(app, 1) })
            add(MenuEntry("Gỡ khỏi màn hình chính") { vm.removeHome(app) })
        } else add(MenuEntry("Thêm vào màn hình chính") { vm.addHome(app) })
        if (inDock) add(MenuEntry("Bỏ khỏi Dock") { vm.unpinDock(app) })
        else if (ui.dock.size < 5) add(MenuEntry("Ghim vào Dock") { vm.pinDock(app) })
        add(MenuEntry("Thông tin ứng dụng") { SystemActions.appInfo(ctx, app) })
        add(MenuEntry("Gỡ cài đặt", danger = true) { SystemActions.uninstall(ctx, app) })
    }
}

@Composable
private fun AppMenu(app: AppInfo, entries: List<MenuEntry>, anim: Float, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val a by animateFloatAsState(if (shown) 1f else 0f, tween(ms(180, anim)), label = "menu")
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } }, contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.windowInsetsPadding(WindowInsets.systemBars).padding(20.dp).fillMaxWidth()
                .graphicsLayer { alpha = a; translationY = (1f - a) * 40.dp.toPx() }
                .glass(RoundedCornerShape(28.dp), elevated = true)
                .pointerInput(Unit) { detectTapGestures { } }.padding(vertical = 8.dp),
        ) {
            Text(app.label, color = p.textDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
            entries.forEach { e ->
                Text(
                    e.label, color = if (e.danger) Color(0xFFFF7A7A) else p.text, fontSize = 17.sp,
                    modifier = Modifier.fillMaxWidth().clickable { e.onClick(); onDismiss() }.padding(horizontal = 20.dp, vertical = 14.dp),
                )
            }
        }
    }
}
