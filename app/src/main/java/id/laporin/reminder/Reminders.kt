package id.laporin.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import id.laporin.MainActivity
import id.laporin.R
import id.laporin.ai.Settings
import id.laporin.data.AppDatabase
import id.laporin.data.TaskStatus
import id.laporin.report.ReportBuilder
import id.laporin.report.ReportStyleStore
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

/** Pengingat: laporan tiap Jumat 16.00 dan task mendekati target tiap hari 08.00. */
object Reminders {
    const val CHANNEL = "laporin_reminders"
    const val EXTRA_TAB = "open_tab"
    private const val WORK_DUE = "reminder_due"
    private const val WORK_REPORT = "reminder_report"

    fun schedule(context: Context) {
        val s = Settings(context)
        val wm = WorkManager.getInstance(context)
        val now = LocalDateTime.now()

        if (s.reminderDue) {
            var next = now.toLocalDate().atTime(LocalTime.of(8, 0))
            if (!next.isAfter(now)) next = next.plusDays(1)
            val req = PeriodicWorkRequestBuilder<DueWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES).build()
            wm.enqueueUniquePeriodicWork(WORK_DUE, ExistingPeriodicWorkPolicy.UPDATE, req)
        } else wm.cancelUniqueWork(WORK_DUE)

        if (s.reminderReport) {
            var next = now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)).atTime(LocalTime.of(16, 0))
            if (!next.isAfter(now)) next = next.plusWeeks(1)
            val req = PeriodicWorkRequestBuilder<ReportWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES).build()
            wm.enqueueUniquePeriodicWork(WORK_REPORT, ExistingPeriodicWorkPolicy.UPDATE, req)
        } else wm.cancelUniqueWork(WORK_REPORT)
    }

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Pengingat", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Pengingat laporan mingguan dan task mendekati target"
            }
        )
    }

    fun notify(context: Context, id: Int, title: String, lines: List<String>, tab: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_TAB, tab)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val style = NotificationCompat.InboxStyle().also { st -> lines.take(6).forEach { st.addLine(it) } }
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(lines.firstOrNull() ?: "")
            .setStyle(style)
            .setColor(0xFF007AFF.toInt())
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }
}

class DueWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val today = LocalDate.now().toEpochDay()
        val tasks = AppDatabase.get(applicationContext).taskDao().getAll()
            .filter { it.status == TaskStatus.ON_PROGRESS && it.dueEpochDay != null && it.dueEpochDay <= today + 1 }
            .sortedBy { it.dueEpochDay }
        if (tasks.isEmpty()) return Result.success()
        val late = tasks.count { it.dueEpochDay!! < today }
        val title = when {
            late > 0 -> "$late task lewat target, ${tasks.size - late} lagi segera"
            else -> "${tasks.size} task targetnya hari ini atau besok"
        }
        val lines = tasks.map { t ->
            val d = t.dueEpochDay!!
            val tag = when { d < today -> "Terlambat"; d == today -> "Hari ini"; else -> "Besok" }
            "$tag · ${t.title}"
        }
        Reminders.notify(applicationContext, 1001, title, lines, tab = 0)
        return Result.success()
    }
}

class ReportWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val tasks = AppDatabase.get(applicationContext).taskDao().getAll()
        val style = ReportStyleStore(applicationContext).load()
        val rel = ReportBuilder.relevant(tasks, System.currentTimeMillis(), 7, style)
        if (rel.isEmpty()) return Result.success()
        val done = rel.count { it.status == TaskStatus.DONE }
        val prog = rel.size - done
        Reminders.notify(
            applicationContext, 1002, "Laporan minggu ini siap dikirim",
            listOf("$done task selesai, $prog masih berjalan.", "Ketuk untuk membuka dan mengirim ke WhatsApp."), tab = 3,
        )
        return Result.success()
    }
}
