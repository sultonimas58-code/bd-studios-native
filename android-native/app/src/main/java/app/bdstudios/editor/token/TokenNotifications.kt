// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.bdstudios.editor.token

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.bdstudios.editor.R

/**
 * The "token runs out tomorrow, buy a new one" reminder and the "it has
 * run out" notice, as alarms on the phone: no server, and they come while
 * the app is closed. Re-armed on every start and after a restart.
 */
object TokenNotifications {
    private const val CHANNEL = "bd_license"
    const val EXTRA_KIND = "kind"
    const val KIND_WARNING = "warning"
    const val KIND_EXPIRED = "expired"
    private const val REQUEST = 41

    private fun channel(context: Context): NotificationChannel {
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.getNotificationChannel(CHANNEL) ?: NotificationChannel(
            CHANNEL, context.getString(R.string.bd_licChannel),
            NotificationManager.IMPORTANCE_HIGH,
        ).also {
            it.description = context.getString(R.string.bd_licChannelNote)
            manager.createNotificationChannel(it)
        }
    }

    /** Arms the reminder for [license], unless it is already armed for this token and time. */
    fun schedule(context: Context, license: License?) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val prefs = context.getSharedPreferences("bd_license", Context.MODE_PRIVATE)
        if (license == null) {
            alarm.cancel(pending(context, 0))
            prefs.edit().remove("armed").apply()
            return
        }
        val key = "${license.id}:${license.expiresAt}"
        if (prefs.getString("armed", null) == key) return
        val now = System.currentTimeMillis()
        val at = if (license.expiresAt - LicenseManager.WARNING_SECONDS > now / 1000) {
            (license.expiresAt - LicenseManager.WARNING_SECONDS) * 1000
        } else {
            now + 60_000
        }
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(context, 0))
        prefs.edit().putString("armed", key).apply()
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pending(context, 0))
        context.getSharedPreferences("bd_license", Context.MODE_PRIVATE).edit().remove("armed").apply()
    }

    private fun pending(context: Context, flags: Int): PendingIntent {
        val intent = Intent(context, LicenseAlarmReceiver::class.java).setAction("app.bdstudios.editor.LICENSE_ALARM")
        return PendingIntent.getBroadcast(context, REQUEST, intent, flags or PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun allowed(context: Context) =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Asks for the notification permission once, on Android 13 and newer. */
    fun requestPermission(activity: android.app.Activity) {
        if (Build.VERSION.SDK_INT >= 33 && !allowed(activity)) {
            activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
    }

    fun show(context: Context, kind: String, license: License?) {
        if (!allowed(context)) return
        channel(context)
        val title: String
        val text: String
        when (kind) {
            KIND_EXPIRED -> {
                title = context.getString(R.string.bd_licExpiredTitle)
                text = context.getString(R.string.bd_licExpiredText)
            }
            else -> {
                val hours = license?.let { ((it.expiresAt - System.currentTimeMillis() / 1000).coerceAtLeast(0) + 3599) / 3600 } ?: 0
                title = context.getString(R.string.bd_licSoonTitle)
                text = context.getString(R.string.bd_licSoonText, hours)
            }
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, app.bdstudios.editor.MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification: Notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.bd_logo)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(if (kind == KIND_EXPIRED) 42 else 43, notification)
        } catch (_: SecurityException) {
        }
    }
}

/** The reminder alarm, and the restart that re-arms it. */
class LicenseAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                TokenNotifications.schedule(context, TokenStore(context).current)
                return
            }
        }
        val manager = LicenseManager.get(context)
        manager.tick()
        val status = manager.status.value
        val license = status.license ?: return
        val kind = if (status.phase == Phase.EXPIRED) TokenNotifications.KIND_EXPIRED else TokenNotifications.KIND_WARNING
        TokenNotifications.show(context, kind, license)
        // One reminder a day while it is still running.
        if (kind == TokenNotifications.KIND_WARNING) {
            val at = (System.currentTimeMillis() + 24 * 3600_000L).coerceAtMost(license.expiresAt * 1000)
            context.getSystemService(AlarmManager::class.java)
                ?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, PendingIntent.getBroadcast(
                    context, 41, Intent(context, LicenseAlarmReceiver::class.java).setAction("app.bdstudios.editor.LICENSE_ALARM"),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ))
        }
    }
}
