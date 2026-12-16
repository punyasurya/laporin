package id.laporin.data

import kotlinx.coroutines.flow.Flow

/** Satu pintu untuk semua perubahan task. Sinkron cloud akan dipasang di sini. */
class TaskRepository(private val dao: TaskDao) {
    val tasks: Flow<List<Task>> = dao.observeAll()

    suspend fun get(id: String) = dao.get(id)
    suspend fun all() = dao.getAll()

    suspend fun save(task: Task) {
        dao.upsert(task.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun setStatus(task: Task, status: TaskStatus) {
        val now = System.currentTimeMillis()
        save(task.copy(status = status, completedAt = if (status == TaskStatus.DONE) now else null))
    }

    /** Soft delete supaya penghapusan juga bisa ikut tersinkron. */
    suspend fun delete(task: Task) = save(task.copy(deleted = true))
}
