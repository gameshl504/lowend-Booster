package com.lowend.booster.core

import android.content.Context

/** Pequeñas preferencias locales (por ejemplo, el estado previo de «No molestar»). */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("lowend_booster", Context.MODE_PRIVATE)

    fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)
    fun putInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()

    fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)
    fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
}
