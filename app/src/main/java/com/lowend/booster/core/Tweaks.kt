package com.lowend.booster.core

import com.lowend.booster.shell.ShellResult
import com.lowend.booster.shell.ShizukuShell

private val OK = ShellResult(0, "", "")

/**
 * Un ajuste del sistema. Los que son [oneShot] se ejecutan una vez y no hay nada
 * que revertir; el resto guarda el valor original y se puede deshacer.
 */
abstract class Tweak(
    val id: String,
    val title: String,
    val description: String,
    val oneShot: Boolean = false
) {
    abstract fun supported(c: Capabilities): Boolean
    abstract suspend fun apply(c: Capabilities, store: Store): ShellResult
    open suspend fun revert(c: Capabilities, store: Store): ShellResult = OK
}

/** Reduce las animaciones del sistema a 0 (la sensación de fluidez mejora mucho). */
object AnimationsTweak : Tweak(
    id = "animations",
    title = "Quitar animaciones",
    description = "Pone las 3 escalas de animación en 0. Todo se siente más rápido."
) {
    private val keys = listOf(
        "window_animation_scale",
        "transition_animation_scale",
        "animator_duration_scale"
    )

    override fun supported(c: Capabilities) = true

    override suspend fun apply(c: Capabilities, store: Store): ShellResult {
        for (k in keys) {
            // Solo guardamos el original la primera vez, para no pisarlo.
            if (store.getString("anim_$k") == null) {
                val current = ShizukuShell.exec("settings get global $k").out.ifBlank { "null" }
                store.putString("anim_$k", current)
            }
            val r = ShizukuShell.exec("settings put global $k 0.0")
            if (!r.ok) return r
        }
        return OK
    }

    override suspend fun revert(c: Capabilities, store: Store): ShellResult {
        for (k in keys) {
            val original = store.getString("anim_$k") ?: "1.0"
            val r = if (original == "null") {
                ShizukuShell.exec("settings delete global $k")
            } else {
                ShizukuShell.exec("settings put global $k $original")
            }
            if (!r.ok) return r
            store.remove("anim_$k")
        }
        return OK
    }
}

/**
 * Baja la resolución de pantalla al 75 %. Es lo que más fps da en GPUs débiles,
 * porque hay menos píxeles que dibujar. Se revierte con `wm size reset`.
 */
object ResolutionTweak : Tweak(
    id = "resolution",
    title = "Bajar resolución",
    description = "Menos píxeles = más fps en GPUs débiles. Elige el nivel abajo; se pide confirmar y si no, se revierte solo."
) {
    override fun supported(c: Capabilities) =
        c.windowSize && c.physicalWidth != null && c.physicalHeight != null

    override suspend fun apply(c: Capabilities, store: Store): ShellResult {
        val scale = store.resScale()
        val w = (c.physicalWidth!! * scale).toInt() / 2 * 2
        val h = (c.physicalHeight!! * scale).toInt() / 2 * 2
        return ShizukuShell.exec("wm size ${w}x$h")
    }

    override suspend fun revert(c: Capabilities, store: Store) =
        ShizukuShell.exec("wm size reset")
}

/** Quita el desenfoque de ventanas (Android 12+): ahorra trabajo de GPU en cada frame. */
object DisableBlurTweak : Tweak(
    id = "blur",
    title = "Quitar desenfoques",
    description = "Desactiva el blur de ventanas y paneles. Menos carga de GPU (Android 12+)."
) {
    override fun supported(c: Capabilities) = c.sdk >= 31

    override suspend fun apply(c: Capabilities, store: Store): ShellResult {
        if (store.getString("blur_orig") == null) {
            store.putString("blur_orig", ShizukuShell.exec("settings get global disable_window_blurs").out.ifBlank { "null" })
        }
        return ShizukuShell.exec("settings put global disable_window_blurs 1")
    }

    override suspend fun revert(c: Capabilities, store: Store): ShellResult {
        val original = store.getString("blur_orig") ?: "null"
        val r = if (original == "null") {
            ShizukuShell.exec("settings delete global disable_window_blurs")
        } else {
            ShizukuShell.exec("settings put global disable_window_blurs $original")
        }
        if (r.ok) store.remove("blur_orig")
        return r
    }
}

/** Borra la caché de todas las apps para recuperar almacenamiento (sin tocar datos). */
object TrimCachesTweak : Tweak(
    id = "trim_caches",
    title = "Limpiar caché",
    description = "Libera almacenamiento borrando solo cachés (no datos ni sesiones). Úsalo de vez en cuando, no antes de jugar: los juegos tienen que regenerar sus shaders y la primera partida da más tirones.",
    oneShot = true
) {
    override fun supported(c: Capabilities) = true
    override suspend fun apply(c: Capabilities, store: Store) =
        ShizukuShell.exec("pm trim-caches 999999999999")
}

/** Cierra procesos en caché para liberar RAM antes de jugar. */
object KillBackgroundTweak : Tweak(
    id = "kill_bg",
    title = "Liberar RAM",
    description = "Cierra los procesos en segundo plano que se pueden cerrar sin riesgo.",
    oneShot = true
) {
    override fun supported(c: Capabilities) = true
    override suspend fun apply(c: Capabilities, store: Store) = ShizukuShell.exec("am kill-all")
}

/** Recompila las apps con el perfil de uso para que abran y carguen más fluido. */
object CompileAllTweak : Tweak(
    id = "compile_all",
    title = "Recompilar apps",
    description = "Optimiza el código de las apps instaladas (speed-profile). Puede tardar varios minutos.",
    oneShot = true
) {
    override fun supported(c: Capabilities) = c.packageCompile
    override suspend fun apply(c: Capabilities, store: Store) =
        ShizukuShell.exec("cmd package compile -m speed-profile -a")
}

object Tweaks {
    val all: List<Tweak> = listOf(
        AnimationsTweak, DisableBlurTweak, ResolutionTweak,
        KillBackgroundTweak, TrimCachesTweak, CompileAllTweak
    )
    val toggles: List<Tweak> get() = all.filter { !it.oneShot }
}
