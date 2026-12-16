package id.laporin.ai

import id.laporin.data.Task
import id.laporin.data.TaskStatus
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Satu aksi hasil uraian perintah suara, ditampilkan untuk dikonfirmasi dulu. */
sealed class VoiceAction {
    data class Add(
        val client: String, val project: String, val title: String,
        val dueEpochDay: Long?, val status: TaskStatus,
    ) : VoiceAction()

    data class SetStatus(val task: Task, val status: TaskStatus) : VoiceAction()
}

data class ParseResult(val actions: List<VoiceAction>, val message: String)

/** Membuat prompt untuk Enrai dan mengurai jawabannya. Tanpa I/O supaya mudah diuji. */
object CommandParser {

    /** Kata kunci untuk membiaskan pengenal suara Android ke istilah kerja. */
    val COMMON_WORDS = listOf(
        "task", "tasknya", "done", "on progress", "progress", "selesai", "target", "deadline",
        "proyek", "project", "klien", "client", "bug fix", "fix", "API", "UI", "UX", "meeting", "MoM", "release",
    )

    /** Pesan user: hasil dengar utama + alternatif dari pengenal suara. */
    fun userMessage(heard: String, alternatives: List<String>): String =
        if (alternatives.isEmpty()) heard
        else heard + "\n\n(Kemungkinan dengar lain: " + alternatives.joinToString(" | ") + ")"

    fun systemPrompt(today: LocalDate, tasks: List<Task>): String {
        val dayName = today.format(DateTimeFormatter.ofPattern("EEEE", Locale("id", "ID")))
        val known = tasks.map { it.client.trim() to it.project.trim() }.distinct()
            .joinToString("\n") { (c, p) -> "- klien: \"$c\", proyek: \"$p\"" }.ifEmpty { "(belum ada)" }
        val open = tasks.filter { it.status == TaskStatus.ON_PROGRESS }.take(80)
            .joinToString("\n") { "- id: ${it.id} | ${it.client} / ${it.project} | ${it.title}" }.ifEmpty { "(belum ada)" }
        val recentDone = tasks.filter { it.status == TaskStatus.DONE }
            .sortedByDescending { it.completedAt ?: 0 }.take(20)
            .joinToString("\n") { "- id: ${it.id} | ${it.client} / ${it.project} | ${it.title}" }.ifEmpty { "(belum ada)" }

        return """
Kamu adalah sekretaris pribadi yang mengubah perintah lisan berbahasa Indonesia menjadi aksi pada daftar task.
Hari ini $dayName, ${today} (format YYYY-MM-DD). Hitung tanggal relatif seperti "besok", "lusa", "Jumat ini", "minggu depan", "akhir bulan" dari tanggal ini.

Teks berasal dari speech-to-text Android sehingga sering salah dengar, terutama istilah Inggris.
Tafsirkan sesuai konteks kerja: "tas", "tes", "test", "tasnya", "tesk", "tak" biasanya berarti "task";
"dan"/"don" bisa berarti "done"; "on proses"/"on progres" = "on progress"; "deadline"/"dedlen" = tenggat.
Bila diberi beberapa kemungkinan dengar, pilih yang paling masuk akal.

Struktur data: Klien -> Proyek -> Task. Contoh: "tambahin task di IAI, proyek IAI Lounge" berarti klien "IAI", proyek "IAI Lounge".
Pakai ejaan nama klien/proyek yang sudah ada bila cocok (abaikan beda huruf besar/kecil atau salah dengar ringan).
Klien dan proyek yang sudah ada:
$known

Task yang sedang On Progress:
$open

Task Done terbaru:
$recentDone

PENTING, judul task akan langsung masuk laporan mingguan ke manajer:
- Ubah omongan santai/campuran (Indonesia, Inggris, bahasa daerah, slang) menjadi satu kalimat laporan kerja berbahasa Indonesia baku yang ringkas dan terstruktur.
- Mulai dengan kata benda kegiatan, misalnya "Penambahan ...", "Perbaikan ...", "Pembuatan ...", "Pengembangan ...", "Setup ...", "Integrasi ...", "Meredesign ...", "Meningkatkan ...". Untuk perbaikan bug boleh "Bug Fix ...".
- Istilah teknis yang lazim tetap dipakai apa adanya (API, controller, UI/UX, POS, login, framerate, dsb).
- Buang kata pengisi ("tolong", "ya", "nih", "gitu", "eh", "apa namanya") dan jangan sebut nama klien/proyek di judul.
- Huruf awal kapital, tanpa titik di akhir.
Contoh gaya: "Penambahan kolom no akun dan nama akun di Laporan Rekap Penjualan", "Bug Fix modul POS menyimpan transaksi sama berulang", "Memindahkan function API ke dalam masing-masing controller", "Setup formulir pendaftaran ketua dan dukungan ketua kompartemen".
Contoh ubahan: "tadi gue benerin bug yang pos nyimpen transaksi dobel" -> "Bug Fix modul POS menyimpan transaksi ganda".
Satu perintah bisa berisi beberapa aksi.

Balas HANYA dengan JSON object berbentuk:
{
  "actions": [
    {"type": "add", "client": "string", "project": "string (kosong bila tidak disebut)", "title": "string", "due_date": "YYYY-MM-DD atau null", "status": "ON_PROGRESS atau DONE"},
    {"type": "set_status", "task_id": "id dari daftar di atas", "status": "DONE atau ON_PROGRESS"}
  ],
  "message": "ringkasan singkat dalam bahasa Indonesia tentang apa yang akan dilakukan, atau pertanyaan bila perintah tidak jelas"
}
Gunakan "add" dengan status DONE bila user bilang sudah mengerjakan sesuatu yang belum ada di daftar.
Gunakan "set_status" bila user bilang task yang sudah ada selesai atau dibuka lagi. Jika tidak ada aksi yang jelas, kirim "actions": [].
""".trim()
    }

    fun requestBody(model: String, system: String, userText: String): String = JSONObject()
        .put("model", model)
        .put("messages", JSONArray()
            .put(JSONObject().put("role", "system").put("content", system))
            .put(JSONObject().put("role", "user").put("content", userText)))
        .put("response_format", JSONObject().put("type", "json_object"))
        .put("max_tokens", 1500)
        .put("temperature", 0.1)
        .put("stream", false)
        .toString()

    /** Ambil isi pesan dari respons chat completions. */
    fun extractContent(responseJson: String): String =
        JSONObject(responseJson).getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content")

    fun parse(content: String, tasks: List<Task>): ParseResult {
        val json = JSONObject(stripFences(content))
        val arr = json.optJSONArray("actions") ?: JSONArray()
        val byId = tasks.associateBy { it.id }
        val actions = (0 until arr.length()).mapNotNull { i ->
            val a = arr.optJSONObject(i) ?: return@mapNotNull null
            when (a.optString("type")) {
                "add" -> {
                    val title = a.optString("title").trim()
                    if (title.isEmpty()) null else VoiceAction.Add(
                        client = a.optStringOrEmpty("client"),
                        project = a.optStringOrEmpty("project"),
                        title = title,
                        dueEpochDay = a.optStringOrEmpty("due_date").let { d ->
                            runCatching { LocalDate.parse(d).toEpochDay() }.getOrNull()
                        },
                        status = statusOf(a.optString("status")) ?: TaskStatus.ON_PROGRESS,
                    )
                }
                "set_status" -> {
                    val task = byId[a.optString("task_id")]
                    val status = statusOf(a.optString("status"))
                    if (task == null || status == null) null else VoiceAction.SetStatus(task, status)
                }
                else -> null
            }
        }
        return ParseResult(actions, json.optStringOrEmpty("message"))
    }

    private fun statusOf(s: String): TaskStatus? = when (s.trim().uppercase()) {
        "DONE", "SELESAI" -> TaskStatus.DONE
        "ON_PROGRESS", "ON PROGRESS", "PROGRESS" -> TaskStatus.ON_PROGRESS
        else -> null
    }

    private fun JSONObject.optStringOrEmpty(key: String): String =
        if (isNull(key)) "" else optString(key).trim().let { if (it == "null") "" else it }

    private fun stripFences(s: String): String {
        val t = s.trim()
        if (!t.startsWith("```")) return t
        return t.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    }
}
