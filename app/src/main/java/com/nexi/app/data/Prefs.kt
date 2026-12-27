package com.nexi.app.data

import android.content.Context
import android.content.SharedPreferences

/** Small settings saved on this phone with SharedPreferences. */
class Prefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("nexi_settings", Context.MODE_PRIVATE)

    /** Session length that Focus Mode starts with. */
    var focusMinutes: Int
        get() = prefs.getInt("focus_minutes", 25)
        set(value) = prefs.edit().putInt("focus_minutes", value).apply()

    /** Whether Home shows the picture at the top. */
    var showBanner: Boolean
        get() = prefs.getBoolean("show_banner", true)
        set(value) = prefs.edit().putBoolean("show_banner", value).apply()

    /** Email filled in on the login screen. Empty means "do not remember". */
    var rememberedEmail: String
        get() = prefs.getString("remembered_email", "") ?: ""
        set(value) = prefs.edit().putString("remembered_email", value).apply()
}
