package com.aura.launcher

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import com.aura.launcher.presentation.AuraRoot
import com.aura.launcher.presentation.LauncherViewModel

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()
    private val dim = ColorDrawable(Color.BLACK).apply { alpha = 0 }

    /** Blur nền thật (API 31+) chỉ dùng được khi hệ thống cho phép cross-window blur. */
    val blurSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && windowManager.isCrossWindowBlurEnabled

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        window.setBackgroundDrawable(dim)
        setContent { AuraRoot(vm, this) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) vm.goHome()   // bấm nút Home → về trang đầu
    }

    fun applyBlur(progress: Float, intensity: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        runCatching {
            val on = blurSupported
            window.setBackgroundBlurRadius(if (on) (progress * intensity * 50f).toInt() else 0)
            dim.alpha = if (on && progress > 0f) (progress * 60).toInt().coerceAtLeast(1) else 0
        }
    }
}
