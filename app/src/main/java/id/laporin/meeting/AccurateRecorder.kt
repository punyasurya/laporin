package id.laporin.meeting

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Mode transkripsi akurat: rekam audio meeting ke file (AAC mono 16 kHz, ±14 MB/jam),
 * lalu kirim ke Whisper (Groq, OpenAI-compatible) setelah rekaman dihentikan.
 */
class AccurateRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    var file: File? = null
        private set

    fun start(): File {
        val f = File(context.cacheDir, "meeting-${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioChannels(1)
        r.setAudioSamplingRate(16_000)
        r.setAudioEncodingBitRate(32_000)
        r.setOutputFile(f.absolutePath)
        r.prepare()
        r.start()
        recorder = r
        file = f
        return f
    }

    fun stop(): File? {
        recorder?.runCatching { stop() }
        recorder?.release()
        recorder = null
        return file
    }

    companion object {
        const val ENDPOINT = "https://api.groq.com/openai/v1/audio/transcriptions"
        const val MODEL = "whisper-large-v3"
        const val MAX_BYTES = 25L * 1024 * 1024

        suspend fun transcribe(file: File, apiKey: String, prompt: String): String = withContext(Dispatchers.IO) {
            if (file.length() > MAX_BYTES) throw IOException("Rekaman terlalu besar (>25 MB, sekitar 1,5 jam). Bagi menjadi beberapa rekaman.")
            val boundary = "----laporin" + UUID.randomUUID()
            val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20_000
                readTimeout = 300_000
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }
            try {
                DataOutputStream(conn.outputStream).use { out ->
                    fun field(name: String, value: String) {
                        out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n")
                        out.write(value.toByteArray()); out.writeBytes("\r\n")
                    }
                    field("model", MODEL)
                    field("language", "id")
                    field("response_format", "text")
                    field("temperature", "0")
                    if (prompt.isNotBlank()) field("prompt", prompt.take(800))
                    out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"${file.name}\"\r\nContent-Type: audio/mp4\r\n\r\n")
                    file.inputStream().use { it.copyTo(out) }
                    out.writeBytes("\r\n--$boundary--\r\n")
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
                when {
                    code in 200..299 -> body.trim()
                    code == 401 -> throw IOException("Kunci Groq ditolak (401). Cek di Pengaturan.")
                    code == 413 -> throw IOException("Rekaman terlalu besar untuk diproses.")
                    code == 429 -> throw IOException("Batas pemakaian Groq tercapai. Coba lagi nanti.")
                    else -> throw IOException("Transkripsi gagal ($code): ${body.take(200)}")
                }
            } finally {
                conn.disconnect()
            }
        }
    }
}
