package com.aura.launcher.system

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import com.aura.launcher.data.AppInfo

object SystemActions {
    private fun toast(ctx: Context, msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

    fun launch(ctx: Context, app: AppInfo) {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.activity))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val opts = ActivityOptions.makeCustomAnimation(ctx, android.R.anim.fade_in, android.R.anim.fade_out).toBundle()
        try { ctx.startActivity(i, opts) }
        catch (e: ActivityNotFoundException) { toast(ctx, "Ứng dụng không còn khả dụng") }
        catch (e: SecurityException) { toast(ctx, "Không thể mở ứng dụng này") }
    }

    fun appInfo(ctx: Context, app: AppInfo) = runCatching {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null)))
    }

    fun uninstall(ctx: Context, app: AppInfo) = runCatching {
        ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null)))
    }

    /** Kéo thanh thông báo xuống (reflection, cần quyền EXPAND_STATUS_BAR). Lỗi thì bỏ qua. */
    @Suppress("WrongConstant")
    fun expandNotifications(ctx: Context) {
        runCatching {
            val sb = ctx.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(sb)
        }
    }
}
