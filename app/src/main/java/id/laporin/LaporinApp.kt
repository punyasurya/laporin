package id.laporin

import android.app.Application
import id.laporin.data.AppDatabase
import id.laporin.data.TaskRepository

class LaporinApp : Application() {
    val repository: TaskRepository by lazy { TaskRepository(AppDatabase.get(this).taskDao()) }
}
