package id.laporin

import android.app.Application
import id.laporin.data.AppDatabase
import id.laporin.data.MeetingRepository
import id.laporin.data.TaskRepository
import id.laporin.sync.CloudSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class LaporinApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val db by lazy { AppDatabase.get(this) }
    val sync: CloudSync by lazy { CloudSync(db.taskDao(), db.meetingDao(), appScope) }
    val repository: TaskRepository by lazy { TaskRepository(db.taskDao(), sync) }
    val meetings: MeetingRepository by lazy { MeetingRepository(db.meetingDao(), sync) }

    override fun onCreate() {
        super.onCreate()
        sync.start()
    }
}
