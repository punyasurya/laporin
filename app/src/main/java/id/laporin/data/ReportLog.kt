package id.laporin.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Laporan yang pernah dikirim/disalin, untuk riwayat mingguan. */
@Entity(tableName = "reports")
data class ReportLog(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val sentAt: Long = System.currentTimeMillis(),
    val text: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

@Dao
interface ReportLogDao {
    @Query("SELECT * FROM reports WHERE deleted = 0 ORDER BY sentAt DESC")
    fun observeAll(): Flow<List<ReportLog>>

    @Query("SELECT * FROM reports WHERE id = :id")
    suspend fun get(id: String): ReportLog?

    @Query("SELECT * FROM reports")
    suspend fun getAllIncludingDeleted(): List<ReportLog>

    @Upsert
    suspend fun upsert(r: ReportLog)
}
