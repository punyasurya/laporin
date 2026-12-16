package id.laporin.data

import id.laporin.sync.CloudSync
import kotlinx.coroutines.flow.Flow

class MeetingRepository(private val dao: MeetingDao, private val sync: CloudSync? = null) {
    val meetings: Flow<List<Meeting>> = dao.observeAll()

    suspend fun get(id: String) = dao.get(id)

    suspend fun save(meeting: Meeting): Meeting {
        val m = meeting.copy(updatedAt = System.currentTimeMillis())
        dao.upsert(m)
        sync?.push(m)
        return m
    }

    suspend fun delete(meeting: Meeting) { save(meeting.copy(deleted = true)) }
}
