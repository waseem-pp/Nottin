package com.nottin.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class AppTheme(val id: String, val label: String, val subtitle: String) {
    MIDNIGHT_PURPLE("purple", "Midnight Purple", "Deep violet glass & glowing purple accents"),
    OBSIDIAN_DARK("obsidian", "Obsidian Dark", "Monochrome black glass & silver-slate finish"),
    OBSIDIAN_BLUE("blue", "Obsidian Blue", "Midnight navy glass & electric cobalt-cyan glow"),
    EMERALD_NOIR("emerald", "Emerald Noir", "Carbon-emerald glass & luminous mint accents"),
    AMBER_GOLD("amber", "Amber Gold", "Onyx-charcoal glass & warm champagne gold"),
    CRIMSON_SLATE("crimson", "Crimson Slate", "Dark slate glass & refined ruby-rose glow"),
}

/** Small settings saved on the phone. */
object Prefs {
    private var sp: SharedPreferences? = null

    var hideAmounts by mutableStateOf(false)
        private set
    var noticesSeenAt by mutableLongStateOf(0L)
        private set
    var noticesClearedAt by mutableLongStateOf(0L)
        private set
    var welcomeAt by mutableLongStateOf(0L)
        private set
    var reminderEnabled by mutableStateOf(true)
        private set
    var reminderMinutes by mutableIntStateOf(300)   // default 5 hours (300 minutes)
        private set
    var appTheme by mutableStateOf(AppTheme.MIDNIGHT_PURPLE)
        private set
    var notifiedUpdateVersion by mutableStateOf("")
        private set

    fun init(ctx: Context) {
        if (sp != null) return
        val p = ctx.getSharedPreferences("nottin_prefs", Context.MODE_PRIVATE)
        sp = p
        hideAmounts = p.getBoolean("hide", false)
        noticesSeenAt = p.getLong("seen", 0L)
        noticesClearedAt = p.getLong("cleared", 0L)
        reminderEnabled = p.getBoolean("reminder_enabled", true)
        reminderMinutes = p.getInt("reminder_minutes", 300).coerceAtLeast(15)
        val savedTheme = p.getString("app_theme", AppTheme.MIDNIGHT_PURPLE.id)
        appTheme = AppTheme.entries.find { it.id == savedTheme } ?: AppTheme.MIDNIGHT_PURPLE
        notifiedUpdateVersion = p.getString("notified_update_ver", "") ?: ""
        val w = p.getLong("welcome_at", 0L)
        if (w == 0L) {
            val now = System.currentTimeMillis()
            p.edit().putLong("welcome_at", now).apply()
            welcomeAt = now
        } else {
            welcomeAt = w
        }
    }

    fun setHide(v: Boolean) { hideAmounts = v; sp?.edit()?.putBoolean("hide", v)?.apply() }
    fun markNoticesSeen() { noticesSeenAt = System.currentTimeMillis(); sp?.edit()?.putLong("seen", noticesSeenAt)?.apply() }
    fun clearNotices() { noticesClearedAt = System.currentTimeMillis(); sp?.edit()?.putLong("cleared", noticesClearedAt)?.apply() }
    fun updateReminderEnabled(v: Boolean) { reminderEnabled = v; sp?.edit()?.putBoolean("reminder_enabled", v)?.apply() }
    fun updateReminderMinutes(mins: Int) {
        val m = mins.coerceAtLeast(15)
        reminderMinutes = m
        sp?.edit()?.putInt("reminder_minutes", m)?.apply()
    }
    fun updateTheme(theme: AppTheme) {
        appTheme = theme
        sp?.edit()?.putString("app_theme", theme.id)?.apply()
    }
    fun markUpdateNotified(version: String) {
        notifiedUpdateVersion = version
        sp?.edit()?.putString("notified_update_ver", version)?.apply()
    }
}
