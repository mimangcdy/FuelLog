package com.example.fuellog.util

import android.content.Context
import android.content.SharedPreferences

/**
 * 设置存储（主题、小数位数）
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var isDarkTheme: Boolean
        get() = prefs.getBoolean("dark_theme", false)
        set(value) = prefs.edit().putBoolean("dark_theme", value).apply()

    var decimalPlaces: Int
        get() = prefs.getInt("decimal_places", 2)
        set(value) = prefs.edit().putInt("decimal_places", value).apply()
}
