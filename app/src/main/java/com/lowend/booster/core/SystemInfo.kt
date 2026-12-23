package com.lowend.booster.core

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs

/** Foto del estado del teléfono en un momento dado. */
data class Snapshot(
    val ramUsedMb: Int = 0,
    val ramTotalMb: Int = 0,
    val ramFreeMb: Int = 0,
    val storageFreeGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val tempC: Float = 0f,
    val batteryPct: Int = 0,
    val charging: Boolean = false,
    /** 0 normal … 6 apagado; -1 si el teléfono no lo informa. */
    val thermalStatus: Int = -1,
    /** ~1.0 = el sistema empezará a limitar la velocidad. null si no está disponible. */
    val thermalHeadroom: Float? = null,
    val powerSave: Boolean = false
)

object SystemInfo {
    private const val GB = 1024f * 1024f * 1024f

    fun read(ctx: Context): Snapshot {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val totalMb = (mi.totalMem / 1_048_576L).toInt()
        val freeMb = (mi.availMem / 1_048_576L).toInt()

        val stat = StatFs(Environment.getDataDirectory().path)

        val bat: Intent? = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp = (bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val level = bat?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = bat?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val plugged = (bat?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0

        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        val status = if (Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus else -1
        val headroom: Float? = if (Build.VERSION.SDK_INT >= 30) {
            pm.getThermalHeadroom(10).takeIf { !it.isNaN() }
        } else null

        return Snapshot(
            ramUsedMb = totalMb - freeMb,
            ramTotalMb = totalMb,
            ramFreeMb = freeMb,
            storageFreeGb = stat.availableBytes / GB,
            storageTotalGb = stat.totalBytes / GB,
            tempC = temp,
            batteryPct = if (level >= 0 && scale > 0) level * 100 / scale else 0,
            charging = plugged,
            thermalStatus = status,
            thermalHeadroom = headroom,
            powerSave = pm.isPowerSaveMode
        )
    }

    fun thermalName(status: Int): String = when (status) {
        0 -> "Normal"
        1 -> "Ligero"
        2 -> "Moderado (limitando)"
        3 -> "Severo (limitando)"
        4 -> "Crítico"
        5 -> "Emergencia"
        6 -> "Apagado"
        else -> "No disponible"
    }
}
