package com.aura.launcher.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.launcher.data.AppInfo
import com.aura.launcher.data.IconCache
import com.aura.launcher.theme.WallpaperTextShadow
import kotlin.math.abs

fun ms(base: Int, anim: Float): Int = (base * anim).toInt()

@Composable
fun AppIcon(app: AppInfo, size: Dp, cache: IconCache) {
    val bmp by produceState<ImageBitmap?>(cache.peek(app), app.key) { value = cache.get(app) }
    Box(Modifier.size(size)) {
        bmp?.let { Image(bitmap = it, contentDescription = app.label, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
fun AppCell(
    app: AppInfo, iconDp: Int, showLabel: Boolean, cache: IconCache,
    onClick: () -> Unit, onLong: () -> Unit, modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (pressed) 0.88f else 1f,
        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium), label = "press",
    )
    val click by rememberUpdatedState(onClick)
    val long by rememberUpdatedState(onLong)
    Column(
        modifier
            .pointerInput(app.key) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { click() }, onLongPress = { long() },
                )
            }
            .graphicsLayer { scaleX = scale; scaleY = scale },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(app, iconDp.dp, cache)
        if (showLabel) {
            Text(
                app.label, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                style = TextStyle(shadow = WallpaperTextShadow),
                modifier = Modifier.padding(top = 6.dp).width((iconDp + 18).dp),
            )
        }
    }
}

/**
 * Vuốt dọc dùng pass Initial nên KHÔNG tranh sự kiện với icon / pager / lưới.
 * [startGate] được kiểm tra lúc chạm xuống (vd: chỉ cho vuốt-đóng khi lưới đang ở đầu).
 */
@Composable
fun Modifier.verticalSwipes(onUp: () -> Unit, onDown: () -> Unit, startGate: () -> Boolean = { true }): Modifier {
    val up by rememberUpdatedState(onUp)
    val down by rememberUpdatedState(onDown)
    val gate by rememberUpdatedState(startGate)
    return pointerInput(Unit) {
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!gate()) return@awaitEachGesture
            val threshold = 110.dp.toPx()
            var dx = 0f; var dy = 0f; var fired = false
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val ch = ev.changes.firstOrNull { it.id == first.id } ?: break
                if (!ch.pressed) break
                val d = ch.positionChange(); dx += d.x; dy += d.y
                if (!fired && abs(dy) > threshold && abs(dy) > abs(dx) * 1.6f) {
                    fired = true
                    if (dy < 0) up() else down()
                }
            }
        }
    }
}
