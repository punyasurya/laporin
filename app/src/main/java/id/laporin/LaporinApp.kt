package id.laporin

import android.app.Application
import id.laporin.data.AppDatabase
import id.laporin.data.TaskRepository
import id.laporin.sync.CloudSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class LaporinApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dao by lazy { AppDatabase.get(this).taskDao() }
    val sync: CloudSync by lazy { CloudSync(dao, appScope) }
    val repository: TaskRepository by lazy { TaskRepository(dao, sync) }

    override fun onCreate() {
        super.onCreate()
        sync.start()
    }
}
