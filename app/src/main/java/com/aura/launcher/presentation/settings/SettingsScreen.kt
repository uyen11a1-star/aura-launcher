package com.aura.launcher.presentation.settings

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.launcher.data.Settings
import com.aura.launcher.data.SettingsStore.K
import com.aura.launcher.presentation.LauncherViewModel
import com.aura.launcher.theme.LocalPalette
import com.aura.launcher.theme.glass

@Composable
fun SettingsScreen(s: Settings, vm: LauncherViewModel, blurAvailable: Boolean, isDefault: Boolean, onSetDefault: () -> Unit, onClose: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    Column(
        Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }
            .background(Color(0x4D000000))
            .windowInsetsPadding(WindowInsets.systemBars)
            .verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Cài đặt", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light, modifier = Modifier.weight(1f))
            Pill("Xong", onClose)
        }
        Section {
            LabeledRow("Launcher mặc định") { Pill(if (isDefault) "Đã đặt ✓" else "Đặt ngay", onSetDefault) }
            LabeledRow("Hình nền") { Pill("Đổi") { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Chọn hình nền")) } }
            LabeledRow("Giao diện") {
                Chip("Tối", s.dark) { vm.put(K.dark, true) }; Chip("Sáng", !s.dark) { vm.put(K.dark, false) }
            }
        }
        Section {
            SliderRow("Kích thước icon", s.iconDp.toFloat(), 48f..72f, 5, { "${it.toInt()} dp" }) { vm.put(K.icon, it.toInt()) }
            LabeledRow("Số cột") { (3..5).forEach { c -> Chip("$c", s.columns == c) { vm.put(K.cols, c) } } }
            SwitchRow("Hiện tên ứng dụng", s.showLabels) { vm.put(K.labels, it) }
        }
        Section {
            SwitchRow("Đồng hồ 12 giờ", s.twelveHour) { vm.put(K.twelve, it) }
        }
        Section {
            SliderRow(
                if (blurAvailable) "Độ mờ nền" else "Độ mờ nền (máy chưa bật blur)",
                s.blur, 0f..1f, 0, { "${(it * 100).toInt()}%" },
            ) { vm.put(K.blur, it) }
            SliderRow("Cường độ hiệu ứng", s.animation, 0f..1.5f, 0, { if (it < 0.05f) "Tắt" else "${(it * 100).toInt()}%" }) { vm.put(K.anim, it) }
        }
        Section {
            Text("Dock & màn hình chính: nhấn giữ một ứng dụng để ghim vào Dock, thêm/gỡ khỏi màn hình chính hoặc dời vị trí.", color = p.textDim, fontSize = 13.sp)
        }
        Section {
            LabeledRow("Đặt lại tất cả") { Pill("Đặt lại") { vm.reset() } }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable private fun Section(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)

@Composable private fun LabeledRow(title: String, trailing: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = LocalPalette.current.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable private fun Pill(text: String, onClick: () -> Unit) {
    Box(Modifier.glass(RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 9.dp)) {
        Text(text, color = LocalPalette.current.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.glass(RoundedCornerShape(18.dp)).background(if (selected) p.text.copy(0.28f) else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
    ) { Text(text, color = p.text, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) }
}

@Composable private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) = LabeledRow(title) {
    val p = LocalPalette.current
    Switch(checked, onChange, colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White, checkedTrackColor = p.accent,
        uncheckedThumbColor = Color.White, uncheckedTrackColor = p.text.copy(0.25f), uncheckedBorderColor = Color.Transparent,
    ))
}

@Composable private fun SliderRow(title: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, show: (Float) -> String, onCommit: (Float) -> Unit) {
    val p = LocalPalette.current
    var v by remember(value) { mutableFloatStateOf(value) }
    Column {
        LabeledRow(title) { Text(show(v), color = p.textDim, fontSize = 14.sp) }
        Slider(v, { v = it }, valueRange = range, steps = steps, onValueChangeFinished = { onCommit(v) },
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = p.text.copy(0.9f), inactiveTrackColor = p.text.copy(0.22f)))
    }
}
