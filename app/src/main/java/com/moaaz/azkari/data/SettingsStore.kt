package com.moaaz.azkari.data

import android.content.Context

data class AzkariSettings(
    val darkMode: Boolean = false,
    val fontSizeSp: Int = 20,
    val vibrateOnTap: Boolean = true,
    val morningReminderEnabled: Boolean = true,
    val eveningReminderEnabled: Boolean = true,
    val sleepReminderEnabled: Boolean = false,
    val periodicIstighfarHours: Int = 0 // 0 = off, 1, 2, 3
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("azkari_prefs", Context.MODE_PRIVATE)

    fun load(): AzkariSettings = AzkariSettings(
        darkMode = prefs.getBoolean("dark_mode", false),
        fontSizeSp = prefs.getInt("font_size_sp", 20).coerceIn(16, 30),
        vibrateOnTap = prefs.getBoolean("vibrate_on_tap", true),
        morningReminderEnabled = prefs.getBoolean("morning_rem", true),
        eveningReminderEnabled = prefs.getBoolean("evening_rem", true),
        sleepReminderEnabled = prefs.getBoolean("sleep_rem", false),
        periodicIstighfarHours = prefs.getInt("periodic_hours", 0)
    )

    fun save(s: AzkariSettings) {
        prefs.edit()
            .putBoolean("dark_mode", s.darkMode)
            .putInt("font_size_sp", s.fontSizeSp.coerceIn(16, 30))
            .putBoolean("vibrate_on_tap", s.vibrateOnTap)
            .putBoolean("morning_rem", s.morningReminderEnabled)
            .putBoolean("evening_rem", s.eveningReminderEnabled)
            .putBoolean("sleep_rem", s.sleepReminderEnabled)
            .putInt("periodic_hours", s.periodicIstighfarHours)
            .apply()
    }
}
