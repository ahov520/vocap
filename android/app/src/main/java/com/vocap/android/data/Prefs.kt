package com.vocap.android.data

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("vocap_prefs", Context.MODE_PRIVATE)

    var currentBook: String
        get() = sp.getString("current_book", "cet4") ?: "cet4"
        set(value) = sp.edit().putString("current_book", value).apply()

    /** 每日新词目标。 */
    var dailyTarget: Int
        get() = sp.getInt("daily_target", 20)
        set(value) = sp.edit().putInt("daily_target", value).apply()

    /** 口音：us / uk */
    var accent: String
        get() = sp.getString("accent", "us") ?: "us"
        set(value) = sp.edit().putString("accent", value).apply()

    /** 进入学习页是否自动朗读单词。 */
    var autoSpeak: Boolean
        get() = sp.getBoolean("auto_speak", true)
        set(value) = sp.edit().putBoolean("auto_speak", value).apply()
}
