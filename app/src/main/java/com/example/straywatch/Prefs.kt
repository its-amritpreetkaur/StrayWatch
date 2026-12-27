package com.example.straywatch

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.straywatch.ui.theme.AppTheme
import com.example.straywatch.ui.theme.AppThemeStyle

/** Settings saved on the phone so they survive closing the app. */
object Prefs {
    private const val KEY_DARK = "dark_mode"
    private const val KEY_NOTIF = "notifications"
    private const val KEY_THEME = "app_theme_style"
    private lateinit var sp: SharedPreferences

    /** Call once in MainActivity.onCreate, before setContent. */
    fun init(context: Context) {
        sp = context.getSharedPreferences("straywatch_prefs", Context.MODE_PRIVATE)
        AppTheme.isDark = sp.getBoolean(KEY_DARK, true)
        val savedTheme = sp.getString(KEY_THEME, "ORANGE") ?: "ORANGE"
        try {
            AppTheme.style = AppThemeStyle.valueOf(savedTheme)
        } catch (_: Exception) {}
    }

    var darkMode: Boolean
        get() = sp.getBoolean(KEY_DARK, true)
        set(value) {
            sp.edit().putBoolean(KEY_DARK, value).apply()
            AppTheme.isDark = value // switches the whole app instantly
        }

    var themeStyle: String
        get() = sp.getString(KEY_THEME, "ORANGE") ?: "ORANGE"
        set(value) {
            sp.edit().putString(KEY_THEME, value).apply()
            try {
                AppTheme.style = AppThemeStyle.valueOf(value)
            } catch (_: Exception) {}
        }

    var notificationsEnabled: Boolean
        get() = sp.getBoolean(KEY_NOTIF, false)
        set(value) { sp.edit().putBoolean(KEY_NOTIF, value).apply() }
}

/** Local notifications. Real push alerts from the server would use Firebase Cloud Messaging (future scope). */
object Notifier {
    const val CHANNEL_ID = "hazard_alerts"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Hazard alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alerts about stray animal hazards near you"
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    /** Android 13+ needs the user's permission; older versions allow notifications by default. */
    fun hasPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 33)
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        else true

    /** Sample alert so the toggle can be demonstrated. Returns true if it was shown. */
    @SuppressLint("MissingPermission")
    fun showTest(context: Context): Boolean {
        if (!Prefs.notificationsEnabled || !hasPermission(context)) return false
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Stray cattle reported nearby")
            .setContentText("Sample alert: a hazard was reported 400m from you on GT Road.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1001, notification)
        return true
    }
}
