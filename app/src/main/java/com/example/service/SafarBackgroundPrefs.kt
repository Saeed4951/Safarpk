package com.example.service

import android.content.Context
import android.provider.Settings

/**
 * Lightweight SharedPreferences wrapper for Background Running & Floating Screen Icon settings.
 * Zero extra dependencies, minimal RAM footprint for budget 2GB/3GB Android phones.
 */
object SafarBackgroundPrefs {
    private const val PREFS_NAME = "safarpk_bg_prefs"
    private const val KEY_BG_ENABLED = "bg_keep_alive_enabled"
    private const val KEY_BUBBLE_ENABLED = "floating_bubble_enabled"
    private const val KEY_BUBBLE_PROMPTED = "floating_bubble_prompted"

    fun isBackgroundEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_BG_ENABLED, true)

    fun setBackgroundEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BG_ENABLED, enabled)
            .apply()
    }

    fun isFloatingBubbleEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_BUBBLE_ENABLED, true)

    fun setFloatingBubbleEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BUBBLE_ENABLED, enabled)
            .apply()
    }

    fun wasBubblePrompted(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_BUBBLE_PROMPTED, false)

    fun markBubblePrompted(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BUBBLE_PROMPTED, true)
            .apply()
    }

    fun canDrawOverlays(context: Context): Boolean =
        Settings.canDrawOverlays(context)
}
