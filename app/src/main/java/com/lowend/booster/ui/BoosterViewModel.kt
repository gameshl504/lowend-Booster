package com.lowend.booster.ui

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lowend.booster.core.AppInfo
import com.lowend.booster.core.Capabilities
import com.lowend.booster.core.PerApp
import com.lowend.booster.core.Store
import com.lowend.booster.core.Tweak
import com.lowend.booster.core.Tweaks
import com.lowend.booster.shell.ShellResult
import com.lowend.booster.shell.ShizukuShell
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

data class UiState(
    val shizuku: ShizukuShell.State = ShizukuShell.State.NOT_RUNNING,
    val caps: Capabilities? = null,
    val active: Set<String> = emptySet(),
    val frozen: Set<String> = emptySet(),
    val tuned: Set<String> = emptySet(),
    val ramUsedMb: Int = 0,
    val ramTotalMb: Int = 0,
    val tempC: Float = 0f,
    val busy: String? = null,
    val log: List<String> = emptyList(),
    val apps: List<AppInfo> = emptyList(),
    val game: AppInfo? = null
) {
    val ready get() = shizuku == ShizukuShell.State.READY && caps != null
}

class BoosterViewModel(private val app: Application) : AndroidViewModel(app) {

    private val store = Store(app)
    private val _ui = MutableStateFlow(
        UiState(active = store.active(), frozen = store.frozen(), tuned = store.tuned())
    )
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private val onBinder = Shizuku.OnBinderReceivedListener { refresh() }
    private val onDead = Shizuku.OnBinderDeadListener { refresh() }
    private val onPermission = Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }

    init {
        Shizuku.addBinderReceivedListenerSticky(onBinder)
        Shizuku.addBinderDeadListener(onDead)
        Shizuku.addRequestPermissionResultListener(onPermission)
        refresh()
        viewModelScope.launch {
            val apps = PerApp.launcherApps(app)
            _ui.update { it.copy(apps = apps) }
        }
        viewModelScope.launch {
            while (true) {
                sampleMonitor()
                delay(2000)
            }
        }
    }

    override fun onCleared() {
        Shizuku.removeBinderReceivedListener(onBinder)
        Shizuku.removeBinderDeadListener(onDead)
        Shizuku.removeRequestPermissionResultListener(onPermission)
    }

    // ---------------------------------------------------------------- estado

    fun refresh() {
        viewModelScope.launch {
            val state = ShizukuShell.state()
            val caps = if (state == ShizukuShell.State.READY) Capabilities.detect() else null
            _ui.update { it.copy(shizuku = state, caps = caps) }
        }
    }

    fun requestPermission() = ShizukuShell.requestPermission()

    private fun sampleMonitor() {
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val totalMb = (mi.totalMem / 1_048_576L).toInt()
        val usedMb = totalMb - (mi.availMem / 1_048_576L).toInt()
        val battery: Intent? = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        _ui.update { it.copy(ramUsedMb = usedMb, ramTotalMb = totalMb, tempC = temp) }
    }

    // ------------------------------------------------------------ utilidades

    private fun log(line: String) = _ui.update { it.copy(log = (listOf(line) + it.log).take(30)) }

    private fun task(name: String, block: suspend () -> Unit) {
        if (_ui.value.busy != null) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = name) }
            try {
                block()
            } finally {
                _ui.update { it.copy(busy = null) }
            }
        }
    }

    private fun report(title: String, r: ShellResult) =
        log(if (r.ok) "✔ $title" else "✘ $title: ${r.message}")

    // --------------------------------------------------------------- ajustes

    fun setTweak(t: Tweak, on: Boolean) = task(t.title) {
        val caps = _ui.value.caps ?: return@task
        val r = if (on) t.apply(caps, store) else t.revert(caps, store)
        if (r.ok) {
            store.setActive(t.id, on)
            _ui.update { it.copy(active = store.active()) }
        }
        report(if (on) t.title else "${t.title} (revertido)", r)
    }

    fun runOnce(t: Tweak) = task(t.title) {
        val caps = _ui.value.caps ?: return@task
        report(t.title, t.apply(caps, store))
    }

    /** Perfil "Jugar": aplica todo lo que este teléfono soporte. */
    fun playProfile() = task("Perfil Jugar") {
        val caps = _ui.value.caps ?: return@task
        for (t in Tweaks.all.filter { it.supported(caps) && it.id != "compile_all" }) {
            if (!t.oneShot && t.id in store.active()) continue
            val r = t.apply(caps, store)
            if (r.ok && !t.oneShot) store.setActive(t.id, true)
            report(t.title, r)
        }
        _ui.update { it.copy(active = store.active()) }
    }

    /** Perfil "Normal": deshace todo lo que se activó. */
    fun normalProfile() = task("Perfil Normal") {
        val caps = _ui.value.caps ?: return@task
        for (t in Tweaks.toggles.filter { it.id in store.active() }) {
            val r = t.revert(caps, store)
            if (r.ok) store.setActive(t.id, false)
            report("${t.title} (revertido)", r)
        }
        _ui.update { it.copy(active = store.active()) }
    }

    // ------------------------------------------------------------- por app

    fun pickGame(app: AppInfo?) = _ui.update { it.copy(game = app) }

    fun gameMode(pkg: String) = task("Modo rendimiento") {
        val r = PerApp.gamePerformanceMode(pkg)
        if (r.ok) store.setTuned(pkg, true)
        _ui.update { it.copy(tuned = store.tuned()) }
        report("Modo rendimiento: $pkg", r)
    }

    fun gameReset(pkg: String) = task("Restaurar juego") {
        val r = PerApp.gameReset(pkg)
        if (r.ok) store.setTuned(pkg, false)
        _ui.update { it.copy(tuned = store.tuned()) }
        report("Restaurado: $pkg", r)
    }

    fun compile(pkg: String) = task("Compilar") {
        report("Compilado: $pkg", PerApp.compile(pkg))
    }

    fun freeze(pkg: String) = task("Congelar") {
        val r = PerApp.freeze(pkg)
        if (r.ok) store.setFrozen(pkg, true)
        _ui.update { it.copy(frozen = store.frozen()) }
        report("Congelada: $pkg", r)
    }

    fun unfreeze(pkg: String) = task("Reactivar") {
        val r = PerApp.unfreeze(pkg)
        if (r.ok) store.setFrozen(pkg, false)
        _ui.update { it.copy(frozen = store.frozen()) }
        report("Reactivada: $pkg", r)
    }
}
