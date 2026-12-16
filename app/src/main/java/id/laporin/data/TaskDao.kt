package id.laporin.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deleted = 0 ORDER BY status ASC, pinned DESC, dueEpochDay IS NULL, dueEpochDay ASC, createdAt DESC")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: String): Task?

    @Query("SELECT * FROM tasks WHERE deleted = 0")
    suspend fun getAll(): List<Task>

    @Query("SELECT * FROM tasks")
    suspend fun getAllIncludingDeleted(): List<Task>

    @Upsert
    suspend fun upsert(task: Task)
}
