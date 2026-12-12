package com.aura.launcher.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.auraStore by preferencesDataStore("aura_settings")

@Immutable
data class Settings(
    val iconDp: Int = 60,
    val columns: Int = 4,
    val twelveHour: Boolean = false,
    val showLabels: Boolean = true,
    val blur: Float = 0.7f,
    val dark: Boolean = true,
    val animation: Float = 1f,
    val dock: List<String>? = null,   // null = dùng mặc định
    val home: List<String>? = null,
)

class SettingsStore(private val context: Context) {
    object K {
        val icon = intPreferencesKey("icon_dp")
        val cols = intPreferencesKey("columns")
        val twelve = booleanPreferencesKey("twelve")
        val labels = booleanPreferencesKey("labels")
        val blur = floatPreferencesKey("blur")
        val dark = booleanPreferencesKey("dark")
        val anim = floatPreferencesKey("anim")
        val dock = stringPreferencesKey("dock")
        val home = stringPreferencesKey("home")
    }

    private fun list(s: String?): List<String>? = s?.let { if (it.isEmpty()) emptyList() else it.split('\n') }

    val flow: Flow<Settings> = context.auraStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            val d = Settings()
            Settings(
                p[K.icon] ?: d.iconDp, p[K.cols] ?: d.columns, p[K.twelve] ?: d.twelveHour,
                p[K.labels] ?: d.showLabels, p[K.blur] ?: d.blur, p[K.dark] ?: d.dark,
                p[K.anim] ?: d.animation, list(p[K.dock]), list(p[K.home]),
            )
        }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) { context.auraStore.edit { it[key] = value } }
    suspend fun setList(key: Preferences.Key<String>, v: List<String>) = set(key, v.joinToString("\n"))
    suspend fun reset() { context.auraStore.edit { it.clear() } }
}
