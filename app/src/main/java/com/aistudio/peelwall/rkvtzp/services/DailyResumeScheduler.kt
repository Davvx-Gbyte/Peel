package com.aistudio.peelwall.rkvtzp.services

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.aistudio.peelwall.rkvtzp.MainActivity
import com.aistudio.peelwall.rkvtzp.R
import com.aistudio.peelwall.rkvtzp.data.WallPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object DailyResumeScheduler {
    const val CHANNEL_ID = "peelwall_daily_resume"
    const val ACTION_DAILY_ALARM = "com.aistudio.peelwall.rkvtzp.action.DAILY_RESUME_ALARM"
    private const val REQUEST_CODE = 4201
    private const val NOTIF_ID = 4202

    fun ensureChannel(context: Context) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.daily_resume_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.daily_resume_channel_desc)
        }
        mgr.createNotificationChannel(channel)
    }

    fun scheduleDaily(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DailyResumeReceiver::class.java).apply {
            action = ACTION_DAILY_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            alarmManager.cancel(pi)
            return
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pi
            )
        }
    }

    fun postResumeNotification(context: Context, title: String, text: String) {
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_blur)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { mgr.notify(NOTIF_ID, notif) }
    }
}

class DailyResumeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = WallPreferencesRepository(context)
                val aiConfig = repo.aiConfig.first()
                if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
                    DailyResumeScheduler.scheduleDaily(
                        context,
                        aiConfig.scheduleEnabled,
                        aiConfig.scheduleHour,
                        aiConfig.scheduleMinute
                    )
                    return@launch
                }

                if (intent.action == DailyResumeScheduler.ACTION_DAILY_ALARM) {
                    val result = AiResumeClient.generateDailyResume(aiConfig)
                    val summary = when (result) {
                        is AiResumeResult.Success -> {
                            repo.saveLastResume(result.text, System.currentTimeMillis())
                            result.text
                        }
                        is AiResumeResult.Error -> aiConfig.lastResumeText.ifBlank { result.message }
                    }
                    DailyResumeScheduler.postResumeNotification(
                        context = context,
                        title = context.getString(R.string.widget_daily_resume_name),
                        text = summary
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }
}
