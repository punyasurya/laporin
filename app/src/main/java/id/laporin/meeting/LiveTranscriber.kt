package id.laporin.meeting

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Transkripsi meeting langsung di HP memakai pengenal suara Android (id-ID).
 * Pengenal suara Android berhenti tiap ada jeda, jadi kita mulai ulang otomatis
 * sampai pengguna menekan Stop. Setiap kalimat final diteruskan ke [onFinal].
 */
class LiveTranscriber(private val context: Context, private val onFinal: (String) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var active = false

    private val _partial = MutableStateFlow("")
    val partial: StateFlow<String> = _partial
    private val _listening = MutableStateFlow(false)
    val listening: StateFlow<Boolean> = _listening
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    val isAvailable: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun start() {
        if (active) return
        active = true
        _error.value = null
        _listening.value = true
        listenOnce()
    }

    fun stop() {
        active = false
        _listening.value = false
        main.removeCallbacksAndMessages(null)
        val p = _partial.value.trim()
        if (p.isNotEmpty()) onFinal(p)
        _partial.value = ""
        recognizer?.run { stopListening(); cancel(); destroy() }
        recognizer = null
    }

    private fun listenOnce() {
        if (!active) return
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(listener)
            recognizer = it
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            // Minta jeda lebih panjang sebelum dianggap selesai bicara.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 15000L)
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS, ArrayList(id.laporin.ai.CommandParser.COMMON_WORDS))
            }
        }
        r.startListening(intent)
    }

    private fun restartSoon() {
        if (!active) return
        main.postDelayed({ listenOnce() }, 150)
    }

    private val listener = object : RecognitionListener {
        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
            _partial.value = ""
            if (!text.isNullOrEmpty()) onFinal(text)
            restartSoon()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let {
                _partial.value = it
            }
        }

        override fun onError(error: Int) {
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT -> restartSoon()
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    _error.value = "Izin mikrofon belum diberikan"; stop()
                }
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                    _error.value = "Koneksi terputus, mencoba lagi…"
                    if (active) main.postDelayed({ listenOnce() }, 1500)
                }
                else -> restartSoon()
            }
        }

        override fun onReadyForSpeech(params: Bundle?) { _error.value = null }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
