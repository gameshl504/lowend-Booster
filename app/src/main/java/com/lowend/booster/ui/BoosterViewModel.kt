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
import com.lowend.booster.core.PerfMeter
import com.lowend.booster.core.ResolutionGuard
import com.lowend.booster.core.Store
import com.lowend.booster.core.Tweak
import com.lowend.booster.core.Tweaks
import com.lowend.booster.shell.ShellResult
import com.lowend.booster.shell.ShizukuShell
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import rikka.shizuku.Shizuku

data class UiState(
    val shizuku: ShizukuShell.State = ShizukuShell.State.NOT_RUNNING,
    val caps: Capabilities? = null,
    val active: Set<String> = emptySet(),
    val frozen: Set<String> = emptySet(),
    val tuned: Set<String> = emptySet(),
    val restricted: Set<String> = emptySet(),
    val resScale: Float = 0.75f,
    val guardSeconds: Int? = null,
    val ramUsedMb: Int = 0,
    val ramTotalMb: Int = 0,
    val tempC: Float = 0f,
    val busy: String? = null,
    val log: List<String> = emptyList(),
    val apps: List<AppInfo> = emptyList(),
    val game: AppInfo? = null,
    val perfNote: String? = null,
    val perfResults: List<String> = emptyList()
) {
    val ready get() = shizuku == ShizukuShell.State.READY && caps != null
}

class BoosterViewModel(private val app: Application) : AndroidViewModel(app) {

    private val store = Store(app)
    private val _ui = MutableStateFlow(
        UiState(
            active = store.active(), frozen = store.frozen(), tuned = store.tuned(),
            restricted = store.restricted(), resScale = store.resScale()
        )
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
        if (t.id == "resolution") {
            if (on && r.ok) startGuard() else if (!on) stopGuard()
        }
    }

    fun runOnce(t: Tweak) = task(t.title) {
        val caps = _ui.value.caps ?: return@task
        report(t.title, t.apply(caps, store))
    }

    /** Perfil "Jugar": aplica todo lo que este teléfono soporte. */
    fun playProfile() = task("Perfil Jugar") {
        val caps = _ui.value.caps ?: return@task
        var resolutionChanged = false
        for (t in Tweaks.all.filter { it.supported(caps) && it.id != "compile_all" && it.id != "trim_caches" }) {
            if (!t.oneShot && t.id in store.active()) continue
            val r = t.apply(caps, store)
            if (r.ok && !t.oneShot) store.setActive(t.id, true)
            if (r.ok && t.id == "resolution") resolutionChanged = true
            report(t.title, r)
        }
        _ui.update { it.copy(active = store.active()) }
        if (resolutionChanged) startGuard()
    }

    /** Perfil "Normal": deshace todo lo que se activó. */
    fun normalProfile() = task("Perfil Normal") {
        val caps = _ui.value.caps ?: return@task
        stopGuard()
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

    // ------------------------------------------------------- abrir y medir

    /** Libera RAM y abre el juego (sin tocar la resolución, que necesita confirmación). */
    fun launchGame(pkg: String) = task("Abrir juego") {
        val caps = _ui.value.caps ?: return@task
        report("Liberar RAM", Tweaks.all.first { it.id == "kill_bg" }.apply(caps, store))
        report("Abrir $pkg", PerApp.launch(pkg))
    }

    /** Empieza a grabar fps durante [seconds] s; el juego debe estar abierto y en pantalla. */
    fun startMeasure(pkg: String, seconds: Int = 60) = task("Medidor") {
        val r = PerfMeter.start(pkg, seconds)
        if (r.ok) {
            val end = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                .format(Date(System.currentTimeMillis() + seconds * 1000L))
            _ui.update { it.copy(perfNote = "Grabando… abre el juego y juega hasta las $end. Luego vuelve y pulsa «Ver resultado».") }
        }
        report("Medidor iniciado ($seconds s)", r)
    }

    fun showMeasure() = task("Resultado") {
        if (!PerfMeter.finished()) {
            _ui.update { it.copy(perfNote = "Todavía grabando o no se ha iniciado. Espera a que termine.") }
            return@task
        }
        val res = PerfMeter.result()
        if (res == null) {
            _ui.update { it.copy(perfNote = "No hubo datos: ¿el juego estaba abierto y en pantalla todo el tiempo?") }
            log("✘ Medidor: sin datos")
        } else {
            val s0 = _ui.value
            val tag = if (s0.active.isNotEmpty() || s0.restricted.isNotEmpty()) "con ajustes" else "sin ajustes"
            val line = "[$tag] ${res.summary()} · %.0f °C".format(s0.tempC)
            _ui.update { it.copy(perfNote = null, perfResults = (listOf(line) + it.perfResults).take(6)) }
            log("✔ Medición: $line")
        }
    }

    // ------------------------------------------------- seguridad: resolución

    private var guardJob: Job? = null

    /** Cuenta atrás de 15 s en pantalla + reversión programada en el shell (20 s). */
    private fun startGuard() {
        guardJob?.cancel()
        guardJob = viewModelScope.launch {
            ResolutionGuard.arm()
            for (sec in 15 downTo 1) {
                _ui.update { it.copy(guardSeconds = sec) }
                delay(1000)
            }
            _ui.update { it.copy(guardSeconds = null) }
            revertResolution("sin confirmar")
        }
    }

    private fun stopGuard() {
        guardJob?.cancel()
        _ui.update { it.copy(guardSeconds = null) }
        viewModelScope.launch { ResolutionGuard.disarm() }
    }

    /** El usuario confirma que la pantalla se ve bien: se mantiene la resolución. */
    fun confirmResolution() = stopGuard()

    /** El usuario no la ve bien: se revierte ya. */
    fun cancelResolution() {
        guardJob?.cancel()
        _ui.update { it.copy(guardSeconds = null) }
        viewModelScope.launch { revertResolution("revertida por el usuario") }
    }

    private suspend fun revertResolution(why: String) {
        val r = ShizukuShell.exec("wm size reset")
        ResolutionGuard.disarm()
        if (r.ok) {
            store.setActive("resolution", false)
            _ui.update { it.copy(active = store.active()) }
        }
        report("Resolución restaurada ($why)", r)
    }

    fun setResScale(v: Float) {
        store.setResScale(v)
        _ui.update { it.copy(resScale = store.resScale()) }
        // Si ya estaba activa, se reaplica con el nuevo nivel (y se vuelve a pedir confirmación).
        if ("resolution" in store.active()) task("Resolución") {
            val caps = _ui.value.caps ?: return@task
            val r = Tweaks.all.first { it.id == "resolution" }.apply(caps, store)
            report("Resolución ${(store.resScale() * 100).roundToInt()} %", r)
            if (r.ok) startGuard()
        }
    }

    // ------------------------------------------------ restringir en segundo plano

    fun restrict(pkg: String) = task("Restringir fondo") {
        val r = PerApp.restrictBackground(pkg)
        if (r.ok) store.setRestricted(pkg, true)
        _ui.update { it.copy(restricted = store.restricted()) }
        report("Fondo restringido: $pkg", r)
    }

    fun allow(pkg: String) = task("Permitir fondo") {
        val r = PerApp.allowBackground(pkg)
        if (r.ok) store.setRestricted(pkg, false)
        _ui.update { it.copy(restricted = store.restricted()) }
        report("Fondo permitido: $pkg", r)
    }

    // ------------------------------------------------------ restaurar todo

    /** Botón de pánico: deshace todo lo que la app haya tocado. */
    fun restoreAll() = task("Restaurar todo") {
        val caps = _ui.value.caps ?: return@task
        guardJob?.cancel()
        _ui.update { it.copy(guardSeconds = null) }
        ResolutionGuard.disarm()
        for (t in Tweaks.toggles) {
            report("${t.title} (revertido)", t.revert(caps, store))
            store.setActive(t.id, false)
        }
        for (p in store.frozen().toList()) {
            val r = PerApp.unfreeze(p)
            if (r.ok) store.setFrozen(p, false)
            report("Reactivada: $p", r)
        }
        for (p in store.restricted().toList()) {
            val r = PerApp.allowBackground(p)
            if (r.ok) store.setRestricted(p, false)
            report("Fondo permitido: $p", r)
        }
        for (p in store.tuned().toList()) {
            val r = PerApp.gameReset(p)
            if (r.ok) store.setTuned(p, false)
            report("Restaurado: $p", r)
        }
        _ui.update {
            it.copy(
                active = store.active(), frozen = store.frozen(),
                restricted = store.restricted(), tuned = store.tuned()
            )
        }
    }
}
