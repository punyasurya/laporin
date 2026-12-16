package id.laporin.ai

import id.laporin.data.Meeting
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ActionItem(val task: String, val pic: String, val dueEpochDay: Long?)

data class Mom(
    val title: String,
    val summary: String,
    val discussion: List<String>,
    val decisions: List<String>,
    val actionItems: List<ActionItem>,
)

/** Prompt dan format Minutes of Meeting. Tanpa I/O supaya mudah diuji. */
object MomBuilder {
    private val ID = Locale("id", "ID")
    private val dateFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", ID)
    private val shortFmt = DateTimeFormatter.ofPattern("d MMM yyyy", ID)

    fun systemPrompt(meetingDate: LocalDate): String = """
Kamu adalah notulis profesional. Dari transkrip meeting (hasil speech-to-text, bisa berantakan, campur bahasa, ada salah dengar)
dan catatan tambahan, susun Minutes of Meeting (MoM) dalam Bahasa Indonesia baku yang ringkas dan terstruktur.
Tanggal meeting: $meetingDate (YYYY-MM-DD). Hitung tanggal relatif ("besok", "Jumat", "minggu depan") dari tanggal ini.

Aturan:
- Perbaiki istilah yang jelas salah dengar sesuai konteks. Jangan mengarang fakta yang tidak ada di transkrip.
- Ringkasan 2-4 kalimat.
- Poin pembahasan dan keputusan berupa kalimat pendek, gaya laporan kerja.
- Action item: tugas konkret yang disepakati, dengan PIC (nama orang, atau "" jika tidak disebut) dan target tanggal bila disebut.
  Tulis tugas dengan gaya laporan kerja, mis. "Penambahan filter cabang pada laporan Neraca Saldo".
- Bila judul meeting tidak diberikan, buat judul singkat.

Balas HANYA JSON object:
{"title": "string", "summary": "string", "discussion": ["string"], "decisions": ["string"],
 "action_items": [{"task": "string", "pic": "string", "due_date": "YYYY-MM-DD atau null"}]}
""".trim()

    fun userMessage(m: Meeting): String = buildString {
        append("Judul: ").append(m.title.ifBlank { "(belum ada)" }).append('\n')
        if (m.client.isNotBlank() || m.project.isNotBlank()) append("Klien/Proyek: ${m.client} / ${m.project}\n")
        if (m.participants.isNotBlank()) append("Peserta: ${m.participants}\n")
        if (m.notes.isNotBlank()) append("\nCatatan tambahan:\n").append(m.notes.trim()).append('\n')
        append("\nTranskrip:\n").append(m.transcript.trim().ifBlank { "(kosong)" })
    }

    fun requestBody(model: String, m: Meeting): String = JSONObject()
        .put("model", model)
        .put("messages", JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt(meetingDate(m))))
            .put(JSONObject().put("role", "user").put("content", userMessage(m))))
        .put("response_format", JSONObject().put("type", "json_object"))
        .put("max_tokens", 4000)
        .put("temperature", 0.2)
        .put("stream", false)
        .toString()

    fun parse(content: String): Mom {
        val t = content.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val j = JSONObject(t)
        fun list(key: String) = j.optJSONArray(key)?.let { a ->
            (0 until a.length()).map { a.optString(it).trim() }.filter { it.isNotEmpty() }
        }.orEmpty()
        val items = j.optJSONArray("action_items")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                val task = o.optString("task").trim()
                if (task.isEmpty()) return@mapNotNull null
                val pic = if (o.isNull("pic")) "" else o.optString("pic").trim()
                val due = if (o.isNull("due_date")) null else runCatching { LocalDate.parse(o.optString("due_date")).toEpochDay() }.getOrNull()
                ActionItem(task, pic, due)
            }
        }.orEmpty()
        return Mom(
            title = j.optString("title").trim(),
            summary = j.optString("summary").trim(),
            discussion = list("discussion"),
            decisions = list("decisions"),
            actionItems = items,
        )
    }

    /** Teks MoM siap kirim ke WhatsApp (pakai *tebal* ala WhatsApp). */
    fun format(m: Meeting, mom: Mom): String = buildString {
        append("*MoM ").append(mom.title.ifBlank { m.title.ifBlank { "Meeting" } }).append("*\n")
        append("Tanggal: ").append(meetingDate(m).format(dateFmt)).append('\n')
        val where = listOf(m.client, m.project).filter { it.isNotBlank() }.joinToString(" · ")
        if (where.isNotEmpty()) append("Klien/Proyek: ").append(where).append('\n')
        if (m.participants.isNotBlank()) append("Peserta: ").append(m.participants.trim()).append('\n')
        if (mom.summary.isNotBlank()) append("\n*Ringkasan*\n").append(mom.summary).append('\n')
        if (mom.discussion.isNotEmpty()) {
            append("\n*Poin Pembahasan*\n")
            mom.discussion.forEachIndexed { i, s -> append(i + 1).append(". ").append(s).append('\n') }
        }
        if (mom.decisions.isNotEmpty()) {
            append("\n*Keputusan*\n")
            mom.decisions.forEachIndexed { i, s -> append(i + 1).append(". ").append(s).append('\n') }
        }
        if (mom.actionItems.isNotEmpty()) {
            append("\n*Action Item*\n")
            mom.actionItems.forEachIndexed { i, a ->
                append(i + 1).append(". ").append(a.task)
                val meta = listOfNotNull(
                    a.pic.takeIf { it.isNotBlank() }?.let { "PIC: $it" },
                    a.dueEpochDay?.let { "Target: ${LocalDate.ofEpochDay(it).format(shortFmt)}" },
                )
                if (meta.isNotEmpty()) append(" (").append(meta.joinToString(", ")).append(")")
                append('\n')
            }
        }
    }.trimEnd()

    fun meetingDate(m: Meeting): LocalDate = Instant.ofEpochMilli(m.startedAt).atZone(ZoneId.systemDefault()).toLocalDate()
}
