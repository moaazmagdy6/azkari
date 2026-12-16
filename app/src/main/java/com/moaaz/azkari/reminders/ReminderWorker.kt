package com.moaaz.azkari.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.moaaz.azkari.AzkariApp
import com.moaaz.azkari.MainActivity
import com.moaaz.azkari.data.AzkariSettings
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString("type") ?: "periodic"
        val (title, body) = when (type) {
            "morning" -> "أذكار الصباح" to "ابدأ يومك بذكر الله وحفظه: أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ"
            "evening" -> "أذكار المساء" to "حصّن نفسك بأذكار المساء: أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ"
            "sleep" -> "أذكار النوم" to "لا تنسَ أذكار النوم وآية الكرسي قبل أن تنام"
            else -> "ألا بذكر الله تطمئن القلوب" to "اذكر الله الآن: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ"
        }

        if (ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            val openIntent = PendingIntent.getActivity(
                applicationContext,
                type.hashCode(),
                Intent(applicationContext, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(applicationContext, AzkariApp.CHANNEL_REMINDERS)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(applicationContext).notify(type.hashCode(), notif)
        }
        return Result.success()
    }

    companion object {
        fun scheduleAll(context: Context, settings: AzkariSettings) {
            val wm = WorkManager.getInstance(context)

            scheduleDaily(wm, "morning", settings.morningReminderEnabled, 7, 0)
            scheduleDaily(wm, "evening", settings.eveningReminderEnabled, 17, 0)
            scheduleDaily(wm, "sleep", settings.sleepReminderEnabled, 22, 30)

            if (settings.periodicIstighfarHours > 0) {
                val req = PeriodicWorkRequestBuilder<ReminderWorker>(
                    settings.periodicIstighfarHours.toLong(),
                    TimeUnit.HOURS
                )
                    .setInputData(workDataOf("type" to "periodic"))
                    .build()
                wm.enqueueUniquePeriodicWork(
                    "azkari_periodic",
                    ExistingPeriodicWorkPolicy.UPDATE,
                    req
                )
            } else {
                wm.cancelUniqueWork("azkari_periodic")
            }
        }

        private fun scheduleDaily(
            wm: WorkManager,
            type: String,
            enabled: Boolean,
            hour: Int,
            minute: Int
        ) {
            val uniqueName = "azkari_$type"
            if (!enabled) {
                wm.cancelUniqueWork(uniqueName)
                return
            }
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_MONTH, 1)
            }
            val initialDelayMs = target.timeInMillis - now.timeInMillis
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf("type" to type))
                .build()
            wm.enqueueUniquePeriodicWork(uniqueName, ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
