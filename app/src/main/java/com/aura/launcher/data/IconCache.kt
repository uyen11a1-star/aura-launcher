package com.aura.launcher.data

import android.content.ComponentName
import android.content.Context
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Icon bitmap 160px, tối đa 120 icon (~12MB) — nạp lười, ngoài main thread. */
class IconCache(private val context: Context, private val px: Int = 160) {
    private val cache = LruCache<String, ImageBitmap>(120)

    fun peek(app: AppInfo): ImageBitmap? = cache.get(app.key)

    suspend fun get(app: AppInfo): ImageBitmap? {
        cache.get(app.key)?.let { return it }
        return withContext(Dispatchers.Default) {
            runCatching {
                context.packageManager.getActivityIcon(ComponentName(app.packageName, app.activity))
                    .toBitmap(px, px).asImageBitmap()
            }.getOrNull()?.also { cache.put(app.key, it) }
        }
    }

    fun clear() = cache.evictAll()
}
