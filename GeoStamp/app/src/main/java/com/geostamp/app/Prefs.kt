package com.geostamp.app

import android.content.Context

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("geostamp", Context.MODE_PRIVATE)

    var showAddress: Boolean
        get() = sp.getBoolean("addr", true)
        set(v) = sp.edit().putBoolean("addr", v).apply()
    var showCoords: Boolean
        get() = sp.getBoolean("coords", true)
        set(v) = sp.edit().putBoolean("coords", v).apply()
    var showTime: Boolean
        get() = sp.getBoolean("time", true)
        set(v) = sp.edit().putBoolean("time", v).apply()
    var showAltitude: Boolean
        get() = sp.getBoolean("alt", false)
        set(v) = sp.edit().putBoolean("alt", v).apply()
    var dms: Boolean
        get() = sp.getBoolean("dms", false)
        set(v) = sp.edit().putBoolean("dms", v).apply()
    var note: String
        get() = sp.getString("note", "") ?: ""
        set(v) = sp.edit().putString("note", v).apply()
}
