package `in`.varanasi.commissionercourt.calendar2027

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object HearingAlarmScheduler {
    const val PREFS_ALARM = "rajaswa_alarm_prefs"
    const val KEY_ENABLED = "alarm_enabled"
    const val KEY_HOUR = "alarm_hour"
    const val KEY_MINUTE = "alarm_minute"
    const val KEY_DIARY_JSON = "cached_diary_json"
    const val CHANNEL_ID = "rajaswa_hearing_alarms"
    const val ACTION_DAILY_ALARM = "in.varanasi.commissionercourt.calendar2027.ACTION_DAILY_HEARING_ALARM"
    private const val REQ_CODE = 9301
    private const val NOTIF_ID = 9302

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Today's Court Hearing Alarms",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Morning alarm reminders for cases listed today in Rajaswa Mitra Case Diary"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 350, 200, 350, 200, 500)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    fun scheduleDailyAlarm(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_ALARM, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CaseAlarmReceiver::class.java).apply {
            action = ACTION_DAILY_ALARM
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        val pi = PendingIntent.getBroadcast(context, REQ_CODE, intent, piFlags)

        if (!enabled) {
            am.cancel(pi)
            return
        }

        val hour = prefs.getInt(KEY_HOUR, 8).coerceIn(0, 23)
        val minute = prefs.getInt(KEY_MINUTE, 30).coerceIn(0, 59)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (_: Exception) {
            am.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }

    fun fireTodayCasesNotification(context: Context, isTest: Boolean) {
        ensureChannel(context)
        val prefs = context.getSharedPreferences(PREFS_ALARM, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_DIARY_JSON, "[]") ?: "[]"
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val todayCases = mutableListOf<String>()

        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("nextDate", "") == today) {
                    val cno = obj.optString("caseNo", "Case")
                    val party = obj.optString("party", "")
                    val court = obj.optString("court", "")
                    val line = buildString {
                        append(cno)
                        if (party.isNotEmpty()) append(" — ").append(party)
                        if (court.isNotEmpty()) append(" (").append(court).append(")")
                    }
                    todayCases.add(line)
                }
            }
        } catch (_: Exception) {}

        if (todayCases.isEmpty() && !isTest) {
            return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        val contentPi = PendingIntent.getActivity(context, REQ_CODE + 1, openIntent, piFlags)

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val title = if (todayCases.isNotEmpty()) {
            "⚖ ${todayCases.size} Court Hearing${if (todayCases.size > 1) "s" else ""} Today"
        } else {
            "🔔 Rajaswa Mitra Hearing Alarm Ready"
        }

        val body = if (todayCases.isNotEmpty()) {
            todayCases.joinToString("\n")
        } else {
            val h = prefs.getInt(KEY_HOUR, 8)
            val m = prefs.getInt(KEY_MINUTE, 30)
            val ampm = if (h >= 12) "PM" else "AM"
            val h12 = if (h % 12 == 0) 12 else h % 12
            val mm = m.toString().padStart(2, '0')
            "No hearings listed for today ($today). Daily reminder is set for $h12:$mm $ampm whenever a case is due."
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(if (todayCases.isNotEmpty()) todayCases.first() else body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 350, 200, 350, 200, 500))
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIF_ID, notif)
    }
}

class CaseAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED) {
            HearingAlarmScheduler.scheduleDailyAlarm(context)
        } else if (action == HearingAlarmScheduler.ACTION_DAILY_ALARM) {
            HearingAlarmScheduler.fireTodayCasesNotification(context, isTest = false)
            HearingAlarmScheduler.scheduleDailyAlarm(context)
        }
    }
}
