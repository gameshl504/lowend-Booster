package com.lowend.booster.core

import android.content.Context

/** Guarda los valores originales (para poder revertir) y qué ajustes están activos. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("lowend_booster", Context.MODE_PRIVATE)

    fun getString(key: String): String? = prefs.getString(key, null)
    fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    fun remove(key: String) = prefs.edit().remove(key).apply()

    private fun getSet(key: String): Set<String> = prefs.getStringSet(key, emptySet()) ?: emptySet()
    private fun putSet(key: String, value: Set<String>) =
        prefs.edit().putStringSet(key, value.toSet()).apply()

    fun active(): Set<String> = getSet("active")
    fun setActive(id: String, on: Boolean) =
        putSet("active", if (on) active() + id else active() - id)

    fun frozen(): Set<String> = getSet("frozen")
    fun setFrozen(pkg: String, on: Boolean) =
        putSet("frozen", if (on) frozen() + pkg else frozen() - pkg)

    fun restricted(): Set<String> = getSet("restricted")
    fun setRestricted(pkg: String, on: Boolean) =
        putSet("restricted", if (on) restricted() + pkg else restricted() - pkg)

    /** Escala de resolución elegida (0.60 – 0.85). Por defecto 0.75. */
    fun resScale(): Float = (getString("res_scale")?.toFloatOrNull() ?: 0.75f).coerceIn(0.6f, 0.85f)
    fun setResScale(v: Float) = putString("res_scale", v.toString())

    fun tuned(): Set<String> = getSet("tuned")
    fun setTuned(pkg: String, on: Boolean) =
        putSet("tuned", if (on) tuned() + pkg else tuned() - pkg)
}
