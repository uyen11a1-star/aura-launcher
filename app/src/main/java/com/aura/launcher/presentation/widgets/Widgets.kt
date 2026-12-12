package com.aura.launcher.presentation.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aura.launcher.theme.LocalPalette
import com.aura.launcher.theme.WallpaperTextShadow
import com.aura.launcher.theme.glass
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import java.time.format.TextStyle as DayStyle
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Đồng hồ tự cập nhật bằng ACTION_TIME_TICK (không polling, không tốn pin). */
@Composable
fun rememberNow(): State<LocalDateTime> {
    val ctx = LocalContext.current
    val st = remember { mutableStateOf(LocalDateTime.now()) }
    DisposableEffect(ctx) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { st.value = LocalDateTime.now() }
        }
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK); addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(ctx, r, f, ContextCompat.RECEIVER_EXPORTED)
        st.value = LocalDateTime.now()
        onDispose { ctx.unregisterReceiver(r) }
    }
    return st
}

@Composable
fun ClockHeader(now: LocalDateTime, twelveHour: Boolean, onLongPress: () -> Unit) {
    val timeFmt = remember(twelveHour) { DateTimeFormatter.ofPattern(if (twelveHour) "h:mm" else "HH:mm") }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()) }
    val big = with(LocalDensity.current) { 92.dp.toSp() }   // cố định theo dp, không phình theo cỡ chữ hệ thống
    val long by rememberUpdatedState(onLongPress)
    Column(
        Modifier.fillMaxWidth().padding(top = 14.dp).pointerInput(Unit) { detectTapGestures(onLongPress = { long() }) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            now.format(timeFmt), color = Color.White, fontSize = big, lineHeight = big,
            fontWeight = FontWeight.Light, letterSpacing = (-3).sp,
            style = TextStyle(shadow = WallpaperTextShadow),
        )
        Text(
            now.format(dateFmt).replaceFirstChar { it.uppercase() }, color = Color.White.copy(0.88f),
            fontSize = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp,
            style = TextStyle(shadow = WallpaperTextShadow),
        )
    }
}

@Composable
fun WidgetRow(now: LocalDateTime) {
    Row(Modifier.fillMaxWidth().height(92.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CalendarWidget(now, Modifier.weight(1f).fillMaxHeight())
        BatteryWidget(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
fun CalendarWidget(now: LocalDateTime, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val wd = remember(now.toLocalDate()) { now.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())).uppercase() }
    val my = remember(now.toLocalDate()) { now.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())) }
    Column(modifier.glass(RoundedCornerShape(26.dp)).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Text(wd, color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, maxLines = 1)
        Text(now.dayOfMonth.toString(), color = p.text, fontSize = 34.sp, fontWeight = FontWeight.Light, lineHeight = 36.sp)
        Text(my, color = p.textDim, fontSize = 11.sp, maxLines = 1)
    }
}

private data class Battery(val percent: Int, val charging: Boolean)

private fun read(i: Intent?): Battery {
    val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return Battery(if (level < 0) 0 else level * 100 / scale, charging)
}

@Composable
fun BatteryWidget(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val b = remember { mutableStateOf(read(ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))) }
    DisposableEffect(ctx) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { b.value = read(i) }
        }
        ContextCompat.registerReceiver(ctx, r, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { ctx.unregisterReceiver(r) }
    }
    val v = b.value
    Column(modifier.glass(RoundedCornerShape(26.dp)).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Text(if (v.charging) "ĐANG SẠC" else "PIN", color = if (v.charging) p.accent else p.textDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
        Text("${v.percent}%", color = p.text, fontSize = 34.sp, fontWeight = FontWeight.Light, lineHeight = 36.sp)
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(p.text.copy(0.18f))) {
            Box(Modifier.fillMaxWidth(v.percent / 100f).fillMaxHeight().clip(CircleShape).background(if (v.percent <= 15 && !v.charging) Color(0xFFFF7A7A) else p.text.copy(0.9f)))
        }
    }
}

@Composable
fun WeekWidget(now: LocalDateTime, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val today = now.toLocalDate()
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    Row(modifier.glass(RoundedCornerShape(26.dp)).padding(horizontal = 10.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        (0..6).forEach { i ->
            val d = monday.plusDays(i.toLong())
            val isToday = d == today
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(d.dayOfWeek.getDisplayName(DayStyle.SHORT, Locale.getDefault()).take(3), color = p.textDim, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(if (isToday) p.text.copy(0.92f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(d.dayOfMonth.toString(), color = if (isToday) (if (p.dark) Color(0xFF0E1218) else Color.White) else p.text, fontSize = 16.sp, fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}
