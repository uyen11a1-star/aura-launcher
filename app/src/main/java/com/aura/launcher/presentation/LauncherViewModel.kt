package com.aura.launcher.presentation

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aura.launcher.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Collections

@Immutable
data class UiState(val apps: List<AppInfo>, val home: List<AppInfo>, val dock: List<AppInfo>, val settings: Settings)

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppRepository(app)
    private val store = SettingsStore(app)
    val icons = IconCache(app)
    val homeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val defaultDock by lazy { repo.defaultDockPackages() }

    private val appsFlow = repo.changes().onStart { emit(Unit) }.conflate().map {
        withContext(Dispatchers.IO) { repo.load() }.also { icons.clear() }
    }

    val ui: StateFlow<UiState?> = combine(appsFlow, store.flow) { apps, s -> resolve(apps, s) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private fun resolve(apps: List<AppInfo>, s: Settings): UiState {
        val byKey = apps.associateBy { it.key }
        val dockKeys = s.dock ?: defaultDock.mapNotNull { p -> apps.firstOrNull { it.packageName == p }?.key }
        val dock = dockKeys.mapNotNull { byKey[it] }.take(5)   // app đã gỡ tự biến mất
        val dockSet = dock.map { it.key }.toSet()
        val homeKeys = s.home ?: apps.filter { it.key !in dockSet }.take(12).map { it.key }
        return UiState(apps, homeKeys.mapNotNull { byKey[it] }, dock, s)
    }

    fun goHome() { homeEvents.tryEmit(Unit) }

    fun <T> put(key: Preferences.Key<T>, v: T) { viewModelScope.launch { store.set(key, v) } }
    fun reset() { viewModelScope.launch { store.reset() } }

    private fun saveDock(l: List<String>) { viewModelScope.launch { store.setList(SettingsStore.K.dock, l) } }
    private fun saveHome(l: List<String>) { viewModelScope.launch { store.setList(SettingsStore.K.home, l) } }

    fun pinDock(a: AppInfo) { val u = ui.value ?: return; if (u.dock.size < 5) saveDock((u.dock.map { it.key } + a.key).distinct()) }
    fun unpinDock(a: AppInfo) { val u = ui.value ?: return; saveDock(u.dock.map { it.key } - a.key) }
    fun addHome(a: AppInfo) { val u = ui.value ?: return; saveHome((u.home.map { it.key } + a.key).distinct()) }
    fun removeHome(a: AppInfo) { val u = ui.value ?: return; saveHome(u.home.map { it.key } - a.key) }
    fun moveHome(a: AppInfo, delta: Int) {
        val u = ui.value ?: return
        val l = u.home.map { it.key }.toMutableList()
        val i = l.indexOf(a.key); val j = i + delta
        if (i < 0 || j !in l.indices) return
        Collections.swap(l, i, j); saveHome(l)
    }
}
