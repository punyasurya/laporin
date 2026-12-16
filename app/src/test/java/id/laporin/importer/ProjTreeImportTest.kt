package id.laporin.importer

import id.laporin.data.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset

class ProjTreeImportTest {
    private val json = """
        {"source":"projtree","version":1,"exported_at":"2026-12-16T13:00:00+07:00","items":[
          {"id":"a1","parent_id":null,"company":"IAI","project":"IAI Lounge - Backend","type":"Bug Fix",
           "title":" Bug Fix modul POS ","note_date":"2026-12-10","is_done":true,
           "done_at":"2026-12-12T10:00:00+07:00","created_at":"2026-12-10T09:00:00+07:00"},
          {"id":"a2","parent_id":"a1","company":"IAI","project":"FINAI","type":null,
           "title":"Setup formulir","note_date":"2026-12-11","is_done":false,"done_at":null,"created_at":null},
          {"id":"a3","company":"X","project":"Y","title":"","is_done":false}
        ]}
    """.trimIndent()

    @Test
    fun parsesItems() {
        val items = ProjTreeImport.parse(json)
        assertEquals(2, items.size)
        assertEquals("Bug Fix modul POS", items[0].title)
        assertEquals("IAI Lounge - Backend", items[0].project)
    }

    @Test
    fun mapsToTasksAndKeepsLocalDueDate() {
        val items = ProjTreeImport.parse(json)
        val done = ProjTreeImport.toTask(items[0], null, ZoneOffset.ofHours(7))
        assertEquals("projtree-a1", done.id)
        assertEquals(TaskStatus.DONE, done.status)
        assertEquals(1797044400000L, done.completedAt)

        val open = ProjTreeImport.toTask(items[1], null, ZoneOffset.ofHours(7))
        assertNull(open.completedAt)
        assertEquals(1796922000000L, open.createdAt) // 2026-12-11 00:00 +07

        val reimport = ProjTreeImport.toTask(items[1], open.copy(dueEpochDay = 99L), ZoneOffset.ofHours(7))
        assertEquals(99L, reimport.dueEpochDay)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOtherFiles() {
        ProjTreeImport.parse("""{"items":[]}""")
    }
}
