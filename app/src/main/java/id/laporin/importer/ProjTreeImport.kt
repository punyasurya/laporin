package id.laporin.importer

import id.laporin.data.Task
import id.laporin.data.TaskStatus
import org.json.JSONObject
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

/** Satu baris catatan dari file ekspor ProjTree (GET /export/laporin). */
data class ProjTreeItem(
    val id: String,
    val company: String,
    val project: String,
    val type: String?,
    val title: String,
    val isDone: Boolean,
    val noteDateEpochDay: Long?,
    val doneAtMillis: Long?,
    val createdAtMillis: Long?,
)

/** Membaca file JSON ekspor ProjTree dan mengubahnya menjadi task Laporin. */
object ProjTreeImport {
    const val ID_PREFIX = "projtree-"

    fun parse(json: String): List<ProjTreeItem> {
        val root = JSONObject(json.trim().removePrefix("﻿"))
        require(root.optString("source") == "projtree") { "Ini bukan file ekspor ProjTree" }
        val arr = root.optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title").trim()
            val id = o.optString("id").trim()
            if (title.isEmpty() || id.isEmpty()) return@mapNotNull null
            ProjTreeItem(
                id = id,
                company = o.str("company"),
                project = o.str("project"),
                type = o.str("type").ifEmpty { null },
                title = title,
                isDone = o.optBoolean("is_done", false),
                noteDateEpochDay = o.str("note_date").let { runCatching { LocalDate.parse(it).toEpochDay() }.getOrNull() },
                doneAtMillis = millis(o.str("done_at")),
                createdAtMillis = millis(o.str("created_at")),
            )
        }
    }

    /**
     * Gabungkan dengan task yang sudah ada. Id tetap ("projtree-<uuid>") sehingga impor ulang
     * memperbarui, bukan menggandakan. Tanggal target dan status hapus lokal dipertahankan.
     */
    fun toTask(item: ProjTreeItem, existing: Task?, zone: ZoneId = ZoneId.systemDefault()): Task {
        val created = item.createdAtMillis
            ?: item.noteDateEpochDay?.let { LocalDate.ofEpochDay(it).atStartOfDay(zone).toInstant().toEpochMilli() }
            ?: System.currentTimeMillis()
        val base = existing ?: Task(id = ID_PREFIX + item.id, title = item.title, createdAt = created)
        return base.copy(
            client = item.company,
            project = item.project,
            title = item.title,
            status = if (item.isDone) TaskStatus.DONE else TaskStatus.ON_PROGRESS,
            completedAt = if (item.isDone) item.doneAtMillis ?: base.completedAt ?: created else null,
            createdAt = created,
        )
    }

    private fun JSONObject.str(key: String): String =
        if (isNull(key)) "" else optString(key).trim().let { if (it == "null") "" else it }

    private fun millis(s: String): Long? =
        if (s.isEmpty()) null else runCatching { OffsetDateTime.parse(s).toInstant().toEpochMilli() }.getOrNull()
}
