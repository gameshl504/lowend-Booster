package com.lowend.booster.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lowend.booster.core.Advice
import com.lowend.booster.core.AppInfo
import com.lowend.booster.core.Apps
import com.lowend.booster.core.Booster
import com.lowend.booster.core.Shortcuts
import com.lowend.booster.core.Snapshot
import com.lowend.booster.core.Store
import com.lowend.booster.core.SystemInfo
import com.lowend.booster.core.Tip
import com.lowend.booster.update.CheckResult
import com.lowend.booster.update.UpdateBus
import com.lowend.booster.update.UpdateInfo
import com.lowend.booster.update.Updater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val snap: Snapshot = Snapshot(),
    val tips: List<Tip> = emptyList(),
    val busy: String? = null,
    val log: List<String> = emptyList(),
    val apps: List<AppInfo> = emptyList(),
    val game: AppInfo? = null,
    val dnd: Boolean = false,
    val dndGranted: Boolean = false,
    val version: String = "",
    val checking: Boolean = false,
    val updateInfo: UpdateInfo? = null,
    val updateText: String? = null,
    val downloadPct: Int? = null
)

class BoosterViewModel(private val app: Application) : AndroidViewModel(app) {

    private val store = Store(app)
    private val _ui = MutableStateFlow(UiState(version = Updater.installedVersion(app)))
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val list = Apps.launcher(app)
            _ui.update { it.copy(apps = list) }
        }
        viewModelScope.launch {
            while (true) {
                refresh()
                delay(2000)
            }
        }
        viewModelScope.launch {
            UpdateBus.message.collect { msg ->
                if (msg != null) {
                    log(msg)
                    _ui.update { it.copy(updateText = msg) }
                    UpdateBus.message.value = null
                }
            }
        }
        checkUpdate(silent = true)
    }

    // ---------------------------------------------------------------- estado

    fun refresh() {
        val snap = SystemInfo.read(app)
        val granted = Booster.dndGranted(app)
        _ui.update {
            it.copy(
                snap = snap,
                tips = Advice.from(snap),
                dndGranted = granted,
                dnd = granted && store.getBoolean("dnd_by_us", false)
            )
        }
    }

    private fun log(line: String) =
        _ui.update { it.copy(log = (listOf(line) + it.log).take(30)) }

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

    fun pickGame(a: AppInfo?) = _ui.update { it.copy(game = a) }

    // --------------------------------------------------------------- acciones

    fun freeRam() = task("Liberar RAM") { doFreeRam() }

    private suspend fun doFreeRam() {
        val r = Booster.freeRam(app)
        log("✔ RAM libre: ${r.beforeMb} → ${r.afterMb} MB (se pidió cerrar ${r.requested} apps)")
    }

    fun launchGame() = task("Abrir juego") {
        val g = _ui.value.game ?: return@task
        doFreeRam()
        log(if (Booster.launch(app, g.pkg)) "✔ Abierto: ${g.label}" else "✘ No se pudo abrir ${g.label}")
    }

    fun setDnd(on: Boolean) {
        if (!Booster.dndGranted(app)) {
            Shortcuts.open(app, Shortcuts.dndAccess())
            log("Concede a LowEnd Booster el acceso a «No molestar», vuelve y actívalo.")
            return
        }
        if (on) Booster.dndOn(app, store) else Booster.dndOff(app, store)
        log(if (on) "✔ No molestar: solo alarmas" else "✔ No molestar desactivado")
        refresh()
    }

    fun open(intent: Intent) {
        if (!Shortcuts.open(app, intent)) log("✘ Tu teléfono no tiene esa pantalla de ajustes.")
    }

    fun openCacheDialog() {
        if (!Shortcuts.open(app, Shortcuts.clearCache())) open(Shortcuts.storage())
    }

    // ----------------------------------------------------------- actualización

    fun checkUpdate(silent: Boolean = false) {
        if (_ui.value.checking) return
        viewModelScope.launch {
            _ui.update { it.copy(checking = true) }
            when (val r = Updater.check(app)) {
                is CheckResult.Available -> {
                    _ui.update {
                        it.copy(updateInfo = r.info, updateText = "Hay una versión nueva: ${r.info.version}.")
                    }
                    log("⬆ Nueva versión disponible: ${r.info.version}")
                }
                is CheckResult.UpToDate -> {
                    _ui.update {
                        it.copy(
                            updateInfo = null,
                            updateText = if (silent) it.updateText else "Estás al día (v${it.version})."
                        )
                    }
                }
                is CheckResult.Failed -> {
                    if (!silent) _ui.update { it.copy(updateText = r.reason) }
                }
            }
            _ui.update { it.copy(checking = false) }
        }
    }

    fun installUpdate() {
        val info = _ui.value.updateInfo ?: return
        if (!app.packageManager.canRequestPackageInstalls()) {
            Shortcuts.open(app, Shortcuts.unknownSources(app.packageName))
            _ui.update {
                it.copy(updateText = "Activa «Permitir desde esta fuente» para LowEnd Booster, vuelve y pulsa Instalar otra vez.")
            }
            return
        }
        task("Descargando actualización") {
            try {
                _ui.update { it.copy(downloadPct = 0, updateText = "Descargando ${info.version}…") }
                val file = Updater.download(app, info) { p -> _ui.update { it.copy(downloadPct = p) } }
                _ui.update {
                    it.copy(downloadPct = null, updateText = "Descargada. Confirma la instalación en la ventana del sistema.")
                }
                Updater.install(app, file)
            } catch (e: Exception) {
                _ui.update { it.copy(downloadPct = null, updateText = "✘ ${e.message ?: "Error al actualizar"}") }
                log("✘ Actualización: ${e.message}")
            }
        }
    }
}
