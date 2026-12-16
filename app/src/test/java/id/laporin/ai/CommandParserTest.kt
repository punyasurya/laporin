package id.laporin.ai

import id.laporin.data.Task
import id.laporin.data.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CommandParserTest {
    private val existing = Task(id = "t1", client = "IAI", project = "IAI Lounge", title = "Meredesign UX dan UI")

    @Test
    fun parsesAddAndSetStatus() {
        val content = """
            {"actions":[
              {"type":"add","client":"IAI","project":"IAI Lounge","title":"Perbaikan halaman login","due_date":"2026-12-17","status":"ON_PROGRESS"},
              {"type":"set_status","task_id":"t1","status":"DONE"},
              {"type":"set_status","task_id":"tidak-ada","status":"DONE"}
            ],"message":"ok"}
        """.trimIndent()
        val r = CommandParser.parse(content, listOf(existing))
        assertEquals(2, r.actions.size)
        val add = r.actions[0] as VoiceAction.Add
        assertEquals("Perbaikan halaman login", add.title)
        assertEquals(LocalDate.of(2026, 12, 17).toEpochDay(), add.dueEpochDay)
        val set = r.actions[1] as VoiceAction.SetStatus
        assertEquals(TaskStatus.DONE, set.status)
    }

    @Test
    fun handlesCodeFencesAndNullDate() {
        val r = CommandParser.parse("```json\n{\"actions\":[{\"type\":\"add\",\"client\":\"IAI\",\"project\":null,\"title\":\"X\",\"due_date\":null}]}\n```", emptyList())
        val add = r.actions.single() as VoiceAction.Add
        assertEquals("", add.project)
        assertEquals(null, add.dueEpochDay)
    }

    @Test
    fun promptMentionsDateAndTasks() {
        val p = CommandParser.systemPrompt(LocalDate.of(2026, 12, 16), listOf(existing))
        assertTrue(p.contains("2026-12-16"))
        assertTrue(p.contains("id: t1"))
    }
}
