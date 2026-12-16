package id.laporin.sync

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import id.laporin.data.Meeting
import id.laporin.data.MeetingDao
import id.laporin.data.ReportLog
import id.laporin.data.ReportLogDao
import id.laporin.data.Task
import id.laporin.data.TaskDao
import id.laporin.data.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Sinkron dua arah antara Room (sumber data layar) dan Firestore:
 * users/{uid}/tasks/{id} dan users/{uid}/meetings/{id}.
 * Konflik: yang terakhir diubah menang (updatedAt). Hapus = soft delete.
 */
class CloudSync(
    private val taskDao: TaskDao,
    private val meetingDao: MeetingDao,
    private val reportDao: ReportLogDao,
    private val scope: CoroutineScope,
) {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    val user: StateFlow<FirebaseUser?> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(l)
        awaitClose { auth.removeAuthStateListener(l) }
    }.stateIn(scope, SharingStarted.Eagerly, auth.currentUser)

    private fun col(uid: String, name: String) = db.collection("users").document(uid).collection(name)

    fun start() {
        scope.launch {
            val regs = mutableListOf<ListenerRegistration>()
            user.collectLatest { u ->
                regs.forEach { it.remove() }; regs.clear()
                if (u == null) return@collectLatest
                regs += syncCollection(
                    col(u.uid, "tasks"), { taskDao.getAllIncludingDeleted() }, { it.id }, { it.updatedAt },
                    ::taskToMap, ::docToTask, { taskDao.get(it) }, { taskDao.upsert(it) },
                )
                regs += syncCollection(
                    col(u.uid, "meetings"), { meetingDao.getAllIncludingDeleted() }, { it.id }, { it.updatedAt },
                    ::meetingToMap, ::docToMeeting, { meetingDao.get(it) }, { meetingDao.upsert(it) },
                )
                regs += syncCollection(
                    col(u.uid, "reports"), { reportDao.getAllIncludingDeleted() }, { it.id }, { it.updatedAt },
                    ::reportToMap, ::docToReport, { reportDao.get(it) }, { reportDao.upsert(it) },
                )
            }
        }
    }

    private suspend fun <T> syncCollection(
        col: CollectionReference,
        allLocal: suspend () -> List<T>,
        id: (T) -> String,
        updatedAt: (T) -> Long,
        toMap: (T) -> Map<String, Any?>,
        fromDoc: (DocumentSnapshot) -> T?,
        getLocal: suspend (String) -> T?,
        upsertLocal: suspend (T) -> Unit,
    ): ListenerRegistration {
        try {
            val remote = col.get().await().documents.mapNotNull(fromDoc).associateBy(id)
            allLocal().forEach { local ->
                val r = remote[id(local)]
                if (r == null || updatedAt(local) > updatedAt(r)) col.document(id(local)).set(toMap(local))
            }
        } catch (e: Exception) {
            Log.w("Laporin", "sinkron awal ${col.id} gagal", e)
        }
        return col.addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            scope.launch {
                snap.documents.forEach { doc ->
                    val r = fromDoc(doc) ?: return@forEach
                    val local = getLocal(id(r))
                    if (local == null || updatedAt(r) > updatedAt(local)) upsertLocal(r)
                }
            }
        }
    }

    fun push(task: Task) {
        val u = auth.currentUser ?: return
        col(u.uid, "tasks").document(task.id).set(taskToMap(task))
    }

    fun push(meeting: Meeting) {
        val u = auth.currentUser ?: return
        col(u.uid, "meetings").document(meeting.id).set(meetingToMap(meeting))
    }

    fun push(report: ReportLog) {
        val u = auth.currentUser ?: return
        col(u.uid, "reports").document(report.id).set(reportToMap(report))
    }

    fun signOut() = auth.signOut()

    private fun reportToMap(r: ReportLog): Map<String, Any?> = mapOf(
        "sentAt" to r.sentAt, "text" to r.text, "updatedAt" to r.updatedAt, "deleted" to r.deleted,
    )

    private fun docToReport(d: DocumentSnapshot): ReportLog? = runCatching {
        ReportLog(
            id = d.id,
            sentAt = d.getLong("sentAt") ?: 0L,
            text = d.getString("text") ?: return null,
            updatedAt = d.getLong("updatedAt") ?: 0L,
            deleted = d.getBoolean("deleted") ?: false,
        )
    }.getOrNull()

    private fun taskToMap(t: Task): Map<String, Any?> = mapOf(
        "client" to t.client, "project" to t.project, "title" to t.title, "status" to t.status.name,
        "dueEpochDay" to t.dueEpochDay, "createdAt" to t.createdAt, "completedAt" to t.completedAt,
        "updatedAt" to t.updatedAt, "deleted" to t.deleted, "pinned" to t.pinned,
    )

    private fun docToTask(d: DocumentSnapshot): Task? = runCatching {
        Task(
            id = d.id,
            client = d.getString("client") ?: "",
            project = d.getString("project") ?: "",
            title = d.getString("title") ?: return null,
            status = runCatching { TaskStatus.valueOf(d.getString("status") ?: "") }.getOrDefault(TaskStatus.ON_PROGRESS),
            dueEpochDay = d.getLong("dueEpochDay"),
            createdAt = d.getLong("createdAt") ?: 0L,
            completedAt = d.getLong("completedAt"),
            updatedAt = d.getLong("updatedAt") ?: 0L,
            deleted = d.getBoolean("deleted") ?: false,
            pinned = d.getBoolean("pinned") ?: false,
        )
    }.getOrNull()

    private fun meetingToMap(m: Meeting): Map<String, Any?> = mapOf(
        "title" to m.title, "client" to m.client, "project" to m.project, "participants" to m.participants,
        "startedAt" to m.startedAt, "transcript" to m.transcript, "notes" to m.notes, "mom" to m.mom,
        "updatedAt" to m.updatedAt, "deleted" to m.deleted,
    )

    private fun docToMeeting(d: DocumentSnapshot): Meeting? = runCatching {
        Meeting(
            id = d.id,
            title = d.getString("title") ?: "",
            client = d.getString("client") ?: "",
            project = d.getString("project") ?: "",
            participants = d.getString("participants") ?: "",
            startedAt = d.getLong("startedAt") ?: 0L,
            transcript = d.getString("transcript") ?: "",
            notes = d.getString("notes") ?: "",
            mom = d.getString("mom") ?: "",
            updatedAt = d.getLong("updatedAt") ?: 0L,
            deleted = d.getBoolean("deleted") ?: false,
        )
    }.getOrNull()
}
