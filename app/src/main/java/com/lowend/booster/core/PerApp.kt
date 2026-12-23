package com.lowend.booster.core

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.lowend.booster.shell.ShellResult
import com.lowend.booster.shell.ShizukuShell

data class AppInfo(val pkg: String, val label: String, val system: Boolean)

/** Ajustes que se aplican a una app concreta (un juego, o bloatware a congelar). */
object PerApp {

    private val PKG = Regex("^[A-Za-z0-9._]+$")

    /** Paquetes que nunca se ofrecen para congelar. */
    private val PROTECTED_PREFIXES = listOf(
        "com.android.systemui", "com.android.settings", "com.android.phone",
        "com.android.dialer", "com.google.android.dialer", "com.samsung.android.dialer",
        "com.android.providers", "com.google.android.gms", "com.google.android.gsf",
        "com.android.vending", "com.android.inputmethod", "com.sec.android.inputmethod",
        "com.google.android.inputmethod", "moe.shizuku", "com.lowend.booster",
        "com.android.shell", "com.android.packageinstaller", "com.google.android.packageinstaller"
    )

    suspend fun launcherApps(context: Context): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val home = pm.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            ?.activityInfo?.packageName
        pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != home }
            .map {
                AppInfo(
                    pkg = it.packageName,
                    label = it.loadLabel(pm).toString(),
                    system = it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun canFreeze(app: AppInfo) = PROTECTED_PREFIXES.none { app.pkg.startsWith(it) }

    private fun valid(pkg: String) = PKG.matches(pkg)
    private fun invalid(pkg: String) = ShellResult(-1, "", "Nombre de paquete inválido: $pkg")

    // ---- Congelar / reactivar (pm disable-user; no desinstala nada) ----
    suspend fun freeze(pkg: String) =
        if (!valid(pkg)) invalid(pkg) else ShizukuShell.exec("pm disable-user --user 0 $pkg")

    suspend fun unfreeze(pkg: String) =
        if (!valid(pkg)) invalid(pkg) else ShizukuShell.exec("pm enable --user 0 $pkg")

    // ---- Restringir fondo: alternativa más segura que congelar ----
    // La app sigue instalada y se abre normal; solo deja de correr en segundo plano.
    suspend fun restrictBackground(pkg: String): ShellResult {
        if (!valid(pkg)) return invalid(pkg)
        val r = ShizukuShell.exec("cmd appops set $pkg RUN_IN_BACKGROUND ignore")
        // Extra, opcional: que Android la trate como "restringida". Si no existe, no pasa nada.
        if (r.ok) ShizukuShell.exec("am set-standby-bucket $pkg restricted")
        return r
    }

    suspend fun allowBackground(pkg: String): ShellResult {
        if (!valid(pkg)) return invalid(pkg)
        val r = ShizukuShell.exec("cmd appops set $pkg RUN_IN_BACKGROUND default")
        if (r.ok) ShizukuShell.exec("am set-standby-bucket $pkg working_set")
        return r
    }

    /** Abre la app (como tocar su icono). */
    suspend fun launch(pkg: String) =
        if (!valid(pkg)) invalid(pkg)
        else ShizukuShell.exec("monkey -p $pkg -c android.intent.category.LAUNCHER 1")

    // ---- Ajustes para juegos ----
    /** Game Manager: solo en teléfonos que lo tengan (Android 12+). */
    suspend fun gamePerformanceMode(pkg: String) =
        if (!valid(pkg)) invalid(pkg) else ShizukuShell.exec("cmd game mode performance $pkg")

    suspend fun gameReset(pkg: String) =
        if (!valid(pkg)) invalid(pkg) else ShizukuShell.exec("cmd game reset $pkg")

    /** Funciona en cualquier Android 7+, con o sin Game Manager. */
    suspend fun compile(pkg: String) =
        if (!valid(pkg)) invalid(pkg)
        else ShizukuShell.exec("cmd package compile -m speed-profile -f $pkg")
}
