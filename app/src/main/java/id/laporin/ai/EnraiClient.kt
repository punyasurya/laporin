package id.laporin.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Klien sederhana untuk Enrai (OpenAI-compatible) /v1/chat/completions. */
class EnraiClient(private val settings: Settings) {

    suspend fun complete(body: String): String = withContext(Dispatchers.IO) {
        val key = settings.apiKey
        if (key.isBlank()) throw IOException("Kunci API Enrai belum diisi. Buka Pengaturan.")
        val conn = (URL("https://enrai.web.id/v1/chat/completions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Content-Type", "application/json")
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            when {
                code in 200..299 -> text
                code == 401 -> throw IOException("Kunci API Enrai ditolak (401). Cek di Pengaturan.")
                code == 429 -> throw IOException("Terlalu banyak permintaan ke Enrai. Coba lagi sebentar.")
                else -> throw IOException("Enrai error $code: ${text.take(200)}")
            }
        } finally {
            conn.disconnect()
        }
    }
}
