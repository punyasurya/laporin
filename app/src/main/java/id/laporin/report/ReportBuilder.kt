package id.laporin.report

import id.laporin.data.Task
import id.laporin.data.TaskStatus

const val MISC_PROJECT = "Lain-lain"
private const val SEPARATOR = "———"

/**
 * Menyusun laporan mingguan persis seperti format WhatsApp Surya:
 * dikelompokkan per proyek, tiap proyek punya "Done:" dan "On Progress:",
 * bagian kosong tidak ditampilkan, antar proyek dipisah "———".
 *
 * Done = selesai dalam [days] hari terakhir. On Progress = semua yang belum selesai.
 */
object ReportBuilder {

    fun build(tasks: List<Task>, nowMillis: Long = System.currentTimeMillis(), days: Int = 7): String {
        val since = nowMillis - days * 24L * 60 * 60 * 1000
        val relevant = tasks.filter { t ->
            !t.deleted && when (t.status) {
                TaskStatus.ON_PROGRESS -> true
                TaskStatus.DONE -> (t.completedAt ?: t.updatedAt) >= since
            }
        }
        if (relevant.isEmpty()) return ""

        val groups = relevant.groupBy { it.project.trim().ifEmpty { MISC_PROJECT } }
        val order = groups.keys.sortedWith(
            compareBy<String> { it.equals(MISC_PROJECT, ignoreCase = true) }.thenBy { it.lowercase() }
        )

        return order.joinToString("\n\n$SEPARATOR\n\n") { project ->
            val items = groups.getValue(project)
            val done = items.filter { it.status == TaskStatus.DONE }.sortedBy { it.completedAt ?: it.updatedAt }
            val progress = items.filter { it.status == TaskStatus.ON_PROGRESS }.sortedBy { it.createdAt }
            buildString {
                append(project).append(":")
                if (done.isNotEmpty()) {
                    append("\nDone:")
                    done.forEach { append("\n* ").append(it.title.trim()) }
                }
                if (progress.isNotEmpty()) {
                    if (done.isNotEmpty()) append("\n")
                    append("\nOn Progress:")
                    progress.forEach { append("\n* ").append(it.title.trim()) }
                }
            }
        }
    }
}
