package id.laporin.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Catatan satu meeting: transkrip, catatan manual, dan MoM hasil AI. */
@Entity(tableName = "meetings")
data class Meeting(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val client: String = "",
    val project: String = "",
    val participants: String = "",
    val startedAt: Long = System.currentTimeMillis(),
    val transcript: String = "",
    val notes: String = "",
    val mom: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

@Dao
interface MeetingDao {
    @Query("SELECT * FROM meetings WHERE deleted = 0 ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<Meeting>>

    @Query("SELECT * FROM meetings WHERE id = :id")
    suspend fun get(id: String): Meeting?

    @Query("SELECT * FROM meetings")
    suspend fun getAllIncludingDeleted(): List<Meeting>

    @Upsert
    suspend fun upsert(meeting: Meeting)
}
