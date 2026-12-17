package id.laporin.report

import id.laporin.data.Task
import id.laporin.data.TaskStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val MISC_PROJECT = "Lain-lain"
const val NO_CLIENT = "Tanpa Klien"

fun Task.clientKey() = client.trim().ifEmpty { NO_CLIENT }
fun Task.projectKey() = project.trim().ifEmpty { MISC_PROJECT }

/**
 * Menyusun laporan mingguan format WhatsApp. Dengan [ReportStyle] default hasilnya persis
 * format asli Surya: per proyek, "Done:" dan "On Progress:", bagian kosong disembunyikan,
 * antar proyek dipisah "———".
 *
 * Done = selesai dalam [days] hari terakhir. On Progress = semua yang belum selesai.
 */
object ReportBuilder {
    private val ID = Locale("id", "ID")
    private val dayMonth = DateTimeFormatter.ofPattern("d MMM", ID)
    private val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", ID)

    /** Task yang masuk laporan (mengikuti periode dan klien yang dipilih). */
    fun relevant(tasks: List<Task>, nowMillis: Long, days: Int, style: ReportStyle): List<Task> {
        val since = nowMillis - days * 24L * 60 * 60 * 1000
        return tasks.filter { t ->
            !t.deleted && !style.isHidden(t.clientKey(), t.projectKey()) && when (t.status) {
                TaskStatus.ON_PROGRESS -> true
                TaskStatus.DONE -> (t.completedAt ?: t.updatedAt) >= since
            }
        }
    }

    fun build(
        tasks: List<Task>,
        nowMillis: Long = System.currentTimeMillis(),
        days: Int = 7,
        style: ReportStyle = ReportStyle(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val relevant = relevant(tasks, nowMillis, days, style)
        if (relevant.isEmpty()) return ""
        val sep = if (style.separator == Separator.NONE) "\n\n" else "\n\n${style.separator.text}\n\n"

        val body = if (style.groupByClient) {
            val clients = relevant.groupBy { it.clientKey() }
            clients.keys.sortedWith(compareBy<String> { it == NO_CLIENT }.thenBy { it.lowercase() })
                .joinToString(sep) { client ->
                    val header = if (client == NO_CLIENT) "*Lainnya*" else "*${client.uppercase(ID)}*"
                    header + "\n\n" + projectBlocks(clients.getValue(client), style).joinToString("\n\n")
                }
        } else {
            projectBlocks(relevant, style).joinToString(sep)
        }

        if (!style.showTitle) return body
        val title = buildString {
            append("*").append(style.titleText.trim().ifEmpty { "Laporan Mingguan" })
            if (style.titlePeriod) {
                val end = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
                val start = end.minusDays((days - 1).toLong())
                append(" (").append(period(start, end)).append(")")
            }
            append("*")
        }
        return title + "\n\n" + body
    }

    private fun period(start: LocalDate, end: LocalDate): String =
        if (start.year == end.year) "${start.format(dayMonth)} – ${end.format(dayMonthYear)}"
        else "${start.format(dayMonthYear)} – ${end.format(dayMonthYear)}"

    private fun projectBlocks(tasks: List<Task>, style: ReportStyle): List<String> {
        val groups = tasks.groupBy { it.projectKey() }
        val order = groups.keys.sortedWith(
            compareBy<String> { it.equals(MISC_PROJECT, ignoreCase = true) }.thenBy { it.lowercase() }
        )
        return order.map { project ->
            val items = groups.getValue(project)
            val done = items.filter { it.status == TaskStatus.DONE }.sortedBy { it.completedAt ?: it.updatedAt }
            val progress = items.filter { it.status == TaskStatus.ON_PROGRESS }.sortedBy { it.createdAt }
            buildString {
                append(if (style.boldProject) "*$project:*" else "$project:")
                val sections = listOf(
                    section(style, true) to done,
                    section(style, false) to progress,
                ).filter { (_, list) -> list.isNotEmpty() || style.showEmptySection }
                sections.forEachIndexed { i, (label, list) ->
                    if (i > 0) append("\n")
                    append("\n").append(label)
                    if (list.isEmpty()) append("\n-")
                    list.forEachIndexed { n, t ->
                        append("\n").append(bullet(style.bullet, n)).append(t.title.trim())
                        val due = t.dueEpochDay
                        if (style.showDue && t.status == TaskStatus.ON_PROGRESS && due != null) {
                            append(" _(target ").append(LocalDate.ofEpochDay(due).format(dayMonth)).append(")_")
                        }
                    }
                }
            }
        }
    }

    private fun section(style: ReportStyle, done: Boolean): String {
        val text = (if (done) style.labels.done else style.labels.progress) + ":"
        val styled = when (style.sectionStyle) {
            LabelStyle.PLAIN -> text
            LabelStyle.BOLD -> "*$text*"
            LabelStyle.ITALIC -> "_${text}_"
        }
        return if (style.sectionEmoji) (if (done) "✅ " else "⏳ ") + styled else styled
    }

    private fun bullet(b: Bullet, index: Int) = when (b) {
        Bullet.STAR -> "* "
        Bullet.DOT -> "• "
        Bullet.DASH -> "- "
        Bullet.NUMBER -> "${index + 1}. "
    }
}
