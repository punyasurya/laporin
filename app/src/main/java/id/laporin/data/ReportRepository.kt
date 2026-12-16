package id.laporin.data

import id.laporin.sync.CloudSync
import kotlinx.coroutines.flow.Flow

class ReportRepository(private val dao: ReportLogDao, private val sync: CloudSync? = null) {
    val reports: Flow<List<ReportLog>> = dao.observeAll()

    suspend fun save(r: ReportLog) {
        val x = r.copy(updatedAt = System.currentTimeMillis())
        dao.upsert(x)
        sync?.push(x)
    }

    suspend fun delete(r: ReportLog) = save(r.copy(deleted = true))
}
