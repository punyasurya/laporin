package id.laporin.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class TaskStatus { ON_PROGRESS, DONE }

/**
 * Satu task. Struktur: Klien -> Proyek -> Task.
 * Tanggal disimpan sebagai epoch day (LocalDate.toEpochDay) dan waktu sebagai epoch millis.
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val client: String = "",
    val project: String = "",
    val title: String,
    val status: TaskStatus = TaskStatus.ON_PROGRESS,
    val dueEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    val pinned: Boolean = false,
)
