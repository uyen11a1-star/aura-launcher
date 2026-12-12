package com.aura.launcher

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refreshDefault() }
    var defaultHome by mutableStateOf(false)
        private set

    private fun checkDefault(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)
        }
        val ri = packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
        return ri?.activityInfo?.packageName == packageName
    }

    private fun refreshDefault() { defaultHome = runCatching { checkDefault() }.getOrDefault(false) }

    /** Hiện hộp thoại hệ thống "Đặt AURA làm ứng dụng màn hình chính"; fallback sang trang Cài đặt. */
    fun requestDefaultHome() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rm = getSystemService(RoleManager::class.java)
                if (rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    if (!rm.isRoleHeld(RoleManager.ROLE_HOME)) roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                }
            }
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }.onFailure { runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) } }
    }

    override fun onResume() { super.onResume(); refreshDefault() }

    /** Blur nền thật (API 31+) chỉ dùng được khi hệ thống cho phép cross-window blur. */
    val blurSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && windowManager.isCrossWindowBlurEnabled

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        window.setBackgroundDrawable(dim)
        setContent { AuraRoot(vm, this) }
        refreshDefault()
        val prefs = getSharedPreferences("aura", MODE_PRIVATE)
        if (!defaultHome && !prefs.getBoolean("asked_default", false)) {   // lần đầu mở: tự hỏi đặt mặc định
            prefs.edit().putBoolean("asked_default", true).apply()
            window.decorView.post { requestDefaultHome() }
        }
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
