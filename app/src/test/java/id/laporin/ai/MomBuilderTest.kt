package id.laporin.ai

import id.laporin.data.Meeting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MomBuilderTest {
    @Test
    fun parsesAndFormats() {
        val mom = MomBuilder.parse(
            """{"title":"Sprint IAI Lounge","summary":"Membahas redesign.","discussion":["Redesign UI"],
               "decisions":["Rilis Jumat"],"action_items":[{"task":"Perbaikan login","pic":"Surya","due_date":"2026-12-18"},
               {"task":"","pic":null,"due_date":null},{"task":"Cek API","pic":null,"due_date":null}]}"""
        )
        assertEquals(2, mom.actionItems.size)
        assertEquals(LocalDate.of(2026, 12, 18).toEpochDay(), mom.actionItems[0].dueEpochDay)
        assertEquals("", mom.actionItems[1].pic)

        val m = Meeting(client = "IAI", project = "IAI Lounge", participants = "Surya, Budi")
        val text = MomBuilder.format(m, mom)
        assertTrue(text.startsWith("*MoM Sprint IAI Lounge*"))
        assertTrue(text.contains("Klien/Proyek: IAI · IAI Lounge"))
        assertTrue(text.contains("1. Perbaikan login (PIC: Surya, Target: 18 Des 2026)"))
        assertTrue(text.contains("2. Cek API\n") || text.endsWith("2. Cek API"))
    }
}
