package com.example.khata.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.khata.data.EntryEntity
import com.example.khata.data.KhataDb
import com.example.khata.data.MIGRATION_3_4
import com.example.khata.data.MIGRATION_4_5
import com.example.khata.data.Prefs
import com.example.khata.data.appSettings
import com.example.khata.domain.formatPaise
import com.example.khata.widget.refreshKhataWidgets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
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
 * M6 background work: posts due recurring entries, then (if enabled) notifies
 * about outstanding peer balances. Plain Worker with its own Room instance —
 * no Hilt worker setup needed.
 */
class DailyWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val db = Room.databaseBuilder(
            applicationContext, KhataDb::class.java, "khata.db"
        ).addMigrations(MIGRATION_3_4, MIGRATION_4_5).fallbackToDestructiveMigration().build()
        try {
            val cal = Calendar.getInstance()
            val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
            val day = cal.get(Calendar.DAY_OF_MONTH)
            db.recurring().getAllOnce().forEach { r ->
                if (r.lastPostedMonth != monthKey && day >= r.dayOfMonth && r.amountPaise > 0) {
                    val c = r.contactPhoneNorm?.let { db.contacts().getByPhone(it) }
                    db.entries().insert(
                        EntryEntity(
                            type = r.type, amountPaise = r.amountPaise,
                            contactPhoneNorm = r.contactPhoneNorm,
                            contactNameSnap = c?.name, contactPhoneSnap = c?.phoneDisplay,
                            category = r.category,
                            note = r.note.ifBlank { "Recurring" },
                            accountName = r.accountName,
                        )
                    )
                    if (r.contactPhoneNorm != null) {
                        db.contacts().touch(r.contactPhoneNorm, System.currentTimeMillis())
                    }
                    db.recurring().markPosted(r.id, monthKey)
                }
            }
            refreshKhataWidgets(applicationContext)
            val prefs = applicationContext.appSettings.data.first()
            if (prefs[Prefs.DAILY_REMINDER] == true) {
                val nets = mutableListOf<Long>()
                db.entries().contactVolumes().forEach { nets += it.netPaise }
                val collect = nets.filter { it > 0 }.sum()
                val pay = nets.filter { it < 0 }.sum()
                if (collect > 0 || pay < 0) {
                    notifyPending(collect, pay)
                }
            }
        } catch (_: Exception) {
            return Result.retry()
        } finally {
            db.close()
        }
        return Result.success()
    }

    private fun notifyPending(collect: Long, pay: Long) {
        val mgr = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.createNotificationChannel(
            NotificationChannel(CHANNEL, "Payment reminders", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val text = "To collect ${formatPaise(collect)} • To pay ${formatPaise(-pay)}"
        val n = NotificationCompat.Builder(applicationContext, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Khata: pending balances")
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        try {
            mgr.notify(1, n)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted — skip silently.
        }
    }
}
