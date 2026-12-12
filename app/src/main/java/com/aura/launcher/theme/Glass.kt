package com.aura.launcher.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
class AuraPalette(val dark: Boolean) {
    val text = if (dark) Color.White else Color(0xFF0E1218)
    val textDim = text.copy(alpha = 0.66f)
    val tint = if (dark) Color(0x33080B12) else Color(0x14FFFFFF)
    val glass = if (dark) listOf(Color(0x3DFFFFFF), Color(0x14FFFFFF)) else listOf(Color(0x99FFFFFF), Color(0x59FFFFFF))
    val rim = listOf(Color.White.copy(0.70f), Color.White.copy(0.06f), Color.White.copy(0.30f))
    val accent = Color(0xFF8DB8FF)
}

val LocalPalette = staticCompositionLocalOf { AuraPalette(true) }

/** Chữ nằm trực tiếp trên wallpaper: luôn trắng + bóng mềm để dễ đọc. */
val WallpaperTextShadow = Shadow(Color(0x73000000), Offset(0f, 2f), 8f)

/**
 * Bề mặt "kính": tint nền + gradient trong mờ + điểm sáng phản chiếu góc trên + viền mảnh
 * chuyển sáng→tối→sáng. Không dùng blur nên rẻ, vẫn đẹp trên máy yếu.
 */
@Composable
fun Modifier.glass(shape: Shape, elevated: Boolean = false): Modifier {
    val p = LocalPalette.current
    return this
        .then(if (elevated) Modifier.shadow(16.dp, shape, clip = false, ambientColor = Color(0x33000000), spotColor = Color(0x40000000)) else Modifier)
        .clip(shape)
        .background(p.tint)
        .background(Brush.verticalGradient(p.glass))
        .drawBehind {
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(if (p.dark) 0.20f else 0.32f), Color.Transparent),
                    center = Offset(size.width * 0.22f, 0f), radius = size.width * 0.75f,
                ),
            )
        }
        .border(0.75.dp, Brush.linearGradient(p.rim), shape)
}
