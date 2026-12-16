package id.laporin.sync

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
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
 * Sinkron dua arah antara Room (sumber data layar) dan Firestore users/{uid}/tasks/{id}.
 * Konflik diselesaikan dengan "yang terakhir diubah menang" (updatedAt).
 * Hapus memakai soft delete supaya ikut tersinkron.
 */
class CloudSync(private val dao: TaskDao, private val scope: CoroutineScope) {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    val user: StateFlow<FirebaseUser?> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(l)
        awaitClose { auth.removeAuthStateListener(l) }
    }.stateIn(scope, SharingStarted.Eagerly, auth.currentUser)

    fun start() {
        scope.launch {
            var reg: ListenerRegistration? = null
            user.collectLatest { u ->
                reg?.remove(); reg = null
                if (u == null) return@collectLatest
                val col = db.collection("users").document(u.uid).collection("tasks")
                try {
                    // 1) Dorong data lokal yang lebih baru dari cloud.
                    val remote = col.get().await().documents.mapNotNull { fromDoc(it) }.associateBy { it.id }
                    dao.getAllIncludingDeleted().forEach { local ->
                        val r = remote[local.id]
                        if (r == null || local.updatedAt > r.updatedAt) col.document(local.id).set(toMap(local))
                    }
                } catch (e: Exception) {
                    Log.w("Laporin", "sinkron awal gagal", e)
                }
                // 2) Dengarkan perubahan dari cloud (HP lain).
                reg = col.addSnapshotListener { snap, err ->
                    if (err != null || snap == null) return@addSnapshotListener
                    scope.launch {
                        snap.documents.forEach { doc ->
                            val r = fromDoc(doc) ?: return@forEach
                            val local = dao.get(r.id)
                            if (local == null || r.updatedAt > local.updatedAt) dao.upsert(r)
                        }
                    }
                }
            }
        }
    }

    /** Kirim satu perubahan. Firestore mengantre otomatis saat offline. */
    fun push(task: Task) {
        val u = auth.currentUser ?: return
        db.collection("users").document(u.uid).collection("tasks").document(task.id).set(toMap(task))
    }

    fun signOut() = auth.signOut()

    private fun toMap(t: Task): Map<String, Any?> = mapOf(
        "client" to t.client,
        "project" to t.project,
        "title" to t.title,
        "status" to t.status.name,
        "dueEpochDay" to t.dueEpochDay,
        "createdAt" to t.createdAt,
        "completedAt" to t.completedAt,
        "updatedAt" to t.updatedAt,
        "deleted" to t.deleted,
    )

    private fun fromDoc(d: DocumentSnapshot): Task? = runCatching {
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
        )
    }.getOrNull()
}
