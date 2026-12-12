package com.aura.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AppRepository(private val context: Context) {
    private val pm = context.packageManager

    @Suppress("DEPRECATION")
    fun load(): List<AppInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0).asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .map { ri ->
                val label = ri.loadLabel(pm).toString()
                AppInfo(
                    ri.activityInfo.packageName, ri.activityInfo.name, label,
                    categoryOf(ri.activityInfo.applicationInfo), normalizeForSearch(label),
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.searchKey }
            .toList()
    }

    @Suppress("DEPRECATION")
    private fun categoryOf(ai: ApplicationInfo): AppCategory = when {
        ai.flags and ApplicationInfo.FLAG_IS_GAME != 0 || ai.category == ApplicationInfo.CATEGORY_GAME -> AppCategory.GAME
        ai.category == ApplicationInfo.CATEGORY_AUDIO || ai.category == ApplicationInfo.CATEGORY_VIDEO ||
            ai.category == ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
        ai.category == ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
        ai.category == ApplicationInfo.CATEGORY_NEWS -> AppCategory.NEWS
        ai.category == ApplicationInfo.CATEGORY_MAPS -> AppCategory.MAPS
        ai.category == ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.WORK
        else -> AppCategory.OTHER
    }

    /** Gói mặc định cho Dock: Điện thoại, Tin nhắn, Trình duyệt, Camera. */
    fun defaultDockPackages(): List<String> = listOf(
        Intent(Intent.ACTION_DIAL),
        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
        Intent(MediaStore.ACTION_IMAGE_CAPTURE),
    ).mapNotNull { pm.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }
        .filter { it != "android" }.distinct()

    /** Phát tín hiệu mỗi khi có app được cài / gỡ / cập nhật. */
    fun changes(): Flow<Unit> = callbackFlow {
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { trySend(Unit) }
        }
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED); addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, r, f, ContextCompat.RECEIVER_EXPORTED)
        awaitClose { context.unregisterReceiver(r) }
    }
}
