package id.laporin.data

import id.laporin.sync.CloudSync
import kotlinx.coroutines.flow.Flow

/** Satu pintu untuk semua perubahan task. Setiap perubahan juga dikirim ke cloud. */
class TaskRepository(private val dao: TaskDao, private val sync: CloudSync? = null) {
    val tasks: Flow<List<Task>> = dao.observeAll()

    suspend fun get(id: String) = dao.get(id)
    suspend fun all() = dao.getAll()

    suspend fun save(task: Task) {
        val t = task.copy(updatedAt = System.currentTimeMillis())
        dao.upsert(t)
        sync?.push(t)
    }

    suspend fun setStatus(task: Task, status: TaskStatus) {
        val now = System.currentTimeMillis()
        save(task.copy(status = status, completedAt = if (status == TaskStatus.DONE) now else null))
    }

    /** Soft delete supaya penghapusan juga bisa ikut tersinkron. */
    suspend fun delete(task: Task) = save(task.copy(deleted = true))
}
