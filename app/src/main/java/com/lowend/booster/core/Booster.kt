package com.lowend.booster.core

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.storage.StorageManager
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class BoostResult(val beforeMb: Int, val afterMb: Int, val requested: Int)

data class AppInfo(val pkg: String, val label: String, val system: Boolean)

/**
 * Acciones que **no necesitan ADB, root ni depuración**: solo permisos normales de Android.
 */
object Booster {

    /** Apps que nunca se tocan. */
    private val PROTECTED = listOf(
        "com.google.android.gms", "com.google.android.gsf", "com.android.", "android"
    )

    /**
     * Pide a Android que cierre los procesos en segundo plano de las apps de usuario.
     * `killBackgroundProcesses` solo afecta a procesos que ya están en segundo plano:
     * no cierra la app que estás usando ni servicios en primer plano (música, llamadas…).
     */
    suspend fun freeRam(ctx: Context): BoostResult = withContext(Dispatchers.Default) {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = ctx.packageManager

        fun freeMb(): Int {
            val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            return (mi.availMem / 1_048_576L).toInt()
        }

        val before = freeMb()
        val home = pm.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0
        )?.activityInfo?.packageName
        val ime = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')

        var requested = 0
        for (info in pm.getInstalledApplications(0)) {
            val p = info.packageName
            if (p == ctx.packageName || p == home || p == ime) continue
            if (PROTECTED.any { p == it || (it.endsWith(".") && p.startsWith(it)) }) continue
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val updatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            if (isSystem && !updatedSystem) continue
            am.killBackgroundProcesses(p)
            requested++
        }

        delay(1500) // Android tarda un momento en liberar la memoria
        BoostResult(before, freeMb(), requested)
    }

    /** Abre la app como si tocaras su icono. */
    fun launch(ctx: Context, pkg: String): Boolean {
        val intent = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        return try {
            ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }

    // ---------------------------------------------------------------- No molestar

    private fun nm(ctx: Context) = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun dndGranted(ctx: Context) = nm(ctx).isNotificationPolicyAccessGranted

    /** Solo permite alarmas. Guarda el modo anterior para devolverlo después. */
    fun dndOn(ctx: Context, store: Store) {
        val n = nm(ctx)
        if (!store.getBoolean("dnd_by_us", false)) {
            store.putInt("dnd_prev", n.currentInterruptionFilter)
        }
        n.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        store.putBoolean("dnd_by_us", true)
    }

    fun dndOff(ctx: Context, store: Store) {
        val prev = store.getInt("dnd_prev", NotificationManager.INTERRUPTION_FILTER_ALL)
        val restore = if (prev == NotificationManager.INTERRUPTION_FILTER_UNKNOWN) {
            NotificationManager.INTERRUPTION_FILTER_ALL
        } else prev
        nm(ctx).setInterruptionFilter(restore)
        store.putBoolean("dnd_by_us", false)
    }
}

/** Atajos a pantallas del sistema (lo que una app no puede cambiar sola, se hace guiado). */
object Shortcuts {
    fun open(ctx: Context, intent: Intent): Boolean = try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: Exception) {
        false
    }

    fun appDetails(pkg: String) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))

    fun developerOptions() = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
    fun batteryOptimization() = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    fun clearCache() = Intent(StorageManager.ACTION_CLEAR_APP_CACHE)
    fun storage() = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
    fun dndAccess() = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    fun unknownSources(pkg: String) =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$pkg"))
}

object Apps {
    /** Apps con icono en el lanzador (lo que el usuario ve y abre). */
    suspend fun launcher(ctx: Context): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != ctx.packageName }
            .map {
                AppInfo(
                    pkg = it.packageName,
                    label = it.loadLabel(pm).toString(),
                    system = (it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                )
            }
            .sortedBy { it.label.lowercase() }
    }
}
