package com.lowend.booster.core

import com.lowend.booster.shell.ShizukuShell

/**
 * Red de seguridad para el cambio de resolución.
 *
 * Antes de bajar la resolución se deja programado, **en el propio shell de Shizuku**,
 * un `wm size reset` que se ejecuta solo a los 20 s a menos que el usuario confirme.
 * Así, aunque Android cierre la app por falta de RAM (algo común con 2 GB) o la
 * pantalla se vea inutilizable, la resolución vuelve sola.
 */
object ResolutionGuard {
    private const val MARKER = "/data/local/tmp/lowend_guard"
    const val FAILSAFE_SECONDS = 20

    suspend fun arm() = ShizukuShell.exec(
        "rm -f $MARKER; touch $MARKER; " +
            "nohup sh -c 'sleep $FAILSAFE_SECONDS; " +
            "if [ -f $MARKER ]; then wm size reset; rm -f $MARKER; fi' " +
            ">/dev/null 2>&1 </dev/null &"
    )

    suspend fun disarm() = ShizukuShell.exec("rm -f $MARKER")
}
