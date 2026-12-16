package id.laporin

import android.app.Application
import id.laporin.data.AppDatabase
import id.laporin.data.MeetingRepository
import id.laporin.data.ReportRepository
import id.laporin.data.TaskRepository
import id.laporin.sync.CloudSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import androidx.glance.appwidget.updateAll

class LaporinApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val db by lazy { AppDatabase.get(this) }
    val sync: CloudSync by lazy { CloudSync(db.taskDao(), db.meetingDao(), db.reportDao(), appScope) }
    val repository: TaskRepository by lazy { TaskRepository(db.taskDao(), sync) }
    val meetings: MeetingRepository by lazy { MeetingRepository(db.meetingDao(), sync) }
    val reports: ReportRepository by lazy { ReportRepository(db.reportDao(), sync) }

    override fun onCreate() {
        super.onCreate()
        sync.start()
        id.laporin.reminder.Reminders.schedule(this)
        // Perbarui widget setiap kali daftar task berubah.
        appScope.launch {
            db.taskDao().observeAll().collectLatest {
                kotlinx.coroutines.delay(800)
                runCatching { id.laporin.widget.LaporinWidget().updateAll(this@LaporinApp) }
            }
        }
    }
}
