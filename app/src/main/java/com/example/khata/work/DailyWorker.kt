package com.example.khata.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.khata.data.Prefs
import com.example.khata.data.appSettings
import com.example.khata.domain.formatPaise
import com.example.khata.domain.mergePeople
import com.example.khata.domain.postDueRules
import com.example.khata.domain.summarizePeople
import com.example.khata.widget.WidgetEntryPoint
import com.example.khata.widget.refreshKhataWidgets
import dagger.hilt.android.EntryPointAccessors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

const val DAILY_WORK = "khata-daily"
private const val CHANNEL = "khata-reminders"

fun scheduleDaily(context: Context) {
    val req = PeriodicWorkRequestBuilder<DailyWorker>(1, TimeUnit.DAYS).build()
    WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork(DAILY_WORK, ExistingPeriodicWorkPolicy.KEEP, req)
}

/**
 * Daily background work: posts due recurring entries via the shared Room instance (B8/B9),
 * then (if enabled) notifies about outstanding peer balances.
 */
class DailyWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val db = EntryPointAccessors
            .fromApplication(applicationContext, WidgetEntryPoint::class.java)
            .db()
        return try {
            postDueRules(db)
            refreshKhataWidgets(applicationContext)
            val prefs = applicationContext.appSettings.data.first()
            if (prefs[Prefs.DAILY_REMINDER] == true) {
                val contacts = db.contacts().getAll()
                val balances = db.entries().contactVolumes()
                val snapshots = db.entries().latestSnapshotsOnce()
                val summary = summarizePeople(mergePeople(contacts, balances, snapshots))
                if (summary.toCollectPaise > 0L || summary.toPayPaise > 0L) {
                    notifyPending(summary.toCollectPaise, summary.toPayPaise)
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun notifyPending(collect: Long, pay: Long) {
        val mgr = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.createNotificationChannel(
            NotificationChannel(CHANNEL, "Payment reminders", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val openIntent = android.content.Intent(applicationContext, com.example.khata.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = android.app.PendingIntent.getActivity(
            applicationContext,
            10,
            openIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val text = "To collect ${formatPaise(collect)} • To pay ${formatPaise(pay)}"
        val n = NotificationCompat.Builder(applicationContext, CHANNEL)
            .setSmallIcon(com.example.khata.R.drawable.ic_stat_khata)
            .setColor(android.graphics.Color.BLACK)
            .setContentTitle("Khata: pending balances")
            .setContentText(text)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            mgr.notify(1, n)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted — skip silently.
        }
    }
}
