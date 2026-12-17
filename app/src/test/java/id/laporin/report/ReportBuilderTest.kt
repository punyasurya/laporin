package id.laporin.report

import id.laporin.data.Task
import id.laporin.data.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ReportBuilderTest {
    private val now = 1_000_000_000_000L
    private val day = 24L * 60 * 60 * 1000

    private fun done(project: String, title: String, ago: Long = day) =
        Task(project = project, title = title, status = TaskStatus.DONE, completedAt = now - ago, createdAt = now - ago - 1)

    private fun prog(project: String, title: String, created: Long = 0) =
        Task(project = project, title = title, createdAt = now - 100 * day + created)

    @Test
    fun matchesWhatsappFormat() {
        val tasks = listOf(
            done("Aplikasi Keuangan (FINAI)", "Bug Fix modul POS"),
            done("IAI Lounge", "Memindahkan function API ke dalam masing-masing controller"),
            prog("IAI Lounge", "Meredesign UX dan UI keseluruhan aplikasi", 1),
            prog("IAI Lounge", "Meningkatkan Framerate aplikasi", 2),
            done("", "Pembuatan platform formulir dan survey"),
            prog("", "Setup formulir pendaftaran"),
            done("IAI Lounge", "Task lama", ago = 10 * day),
        )
        val expected = """
            Aplikasi Keuangan (FINAI):
            Done:
            * Bug Fix modul POS

            ———

            IAI Lounge:
            Done:
            * Memindahkan function API ke dalam masing-masing controller

            On Progress:
            * Meredesign UX dan UI keseluruhan aplikasi
            * Meningkatkan Framerate aplikasi

            ———

            Lain-lain:
            Done:
            * Pembuatan platform formulir dan survey

            On Progress:
            * Setup formulir pendaftaran
        """.trimIndent()
        assertEquals(expected, ReportBuilder.build(tasks, now))
    }

    @Test
    fun emptyWhenNothingRelevant() {
        assertEquals("", ReportBuilder.build(listOf(done("X", "lama", ago = 30 * day)), now))
    }
}

class ReportStyleTest {
    private val now = 1_000_000_000_000L
    private val day = 24L * 60 * 60 * 1000

    @Test
    fun styledReportWithClientGroupingAndExclusion() {
        val tasks = listOf(
            Task(client = "IAI", project = "IAI Lounge", title = "Redesign UI", createdAt = 1),
            Task(client = "IAI", project = "FINAI", title = "Bug Fix POS", status = TaskStatus.DONE, completedAt = now - day),
            Task(client = "Pribadi", project = "Blog", title = "Tulis artikel", createdAt = 2),
        )
        val style = ReportStyle(
            groupByClient = true, boldProject = true, sectionStyle = LabelStyle.BOLD,
            labels = SectionLabels.ID, bullet = Bullet.NUMBER, excludedClients = setOf("Pribadi"),
        )
        val expected = """
            *IAI*

            *FINAI:*
            *Selesai:*
            1. Bug Fix POS

            *IAI Lounge:*
            *Dalam Proses:*
            1. Redesign UI
        """.trimIndent()
        assertEquals(expected, ReportBuilder.build(tasks, now, style = style))
    }

    @Test
    fun styleRoundTripsThroughJson() {
        val s = ReportStyle(
            showTitle = true, bullet = Bullet.DOT, excludedClients = setOf("A", "B"),
            excludedProjects = setOf(ReportStyle.projectId("IAI", "FINAI")), excludedTasks = setOf("t1"),
        )
        assertEquals(s, ReportStyle.fromJson(s.toJson()))
    }

    @Test
    fun hiddenProjectIsLeftOut() {
        val tasks = listOf(
            Task(client = "IAI", project = "IAI Lounge", title = "Redesign UI", createdAt = 1),
            Task(client = "IAI", project = "FINAI", title = "Bug Fix POS", status = TaskStatus.DONE, completedAt = now - day),
            Task(client = "Lain", project = "FINAI", title = "Proyek sama nama", createdAt = 2),
        )
        val style = ReportStyle(excludedProjects = setOf(ReportStyle.projectId("IAI", "FINAI")))
        val report = ReportBuilder.build(tasks, now, style = style)
        assertEquals(false, report.contains("Bug Fix POS"))
        assertEquals(true, report.contains("Redesign UI"))
        assertEquals(true, report.contains("Proyek sama nama"))
    }

    @Test
    fun hiddenTaskIsLeftOut() {
        val hidden = Task(client = "IAI", project = "IAI Lounge", title = "Rahasia", createdAt = 1)
        val shown = Task(client = "IAI", project = "IAI Lounge", title = "Redesign UI", createdAt = 2)
        val report = ReportBuilder.build(listOf(hidden, shown), now, style = ReportStyle(excludedTasks = setOf(hidden.id)))
        assertEquals(false, report.contains("Rahasia"))
        assertEquals(true, report.contains("Redesign UI"))
    }
}
