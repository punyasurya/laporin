package id.laporin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.laporin.LaporinApp
import id.laporin.ai.ActionItem
import id.laporin.ai.CommandParser
import id.laporin.ai.EnraiClient
import id.laporin.ai.MomBuilder
import id.laporin.ai.Settings
import id.laporin.data.Meeting
import id.laporin.data.Task
import id.laporin.meeting.AccurateRecorder
import id.laporin.meeting.LiveTranscriber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class MomUi {
    data object Idle : MomUi()
    data object Loading : MomUi()
    data class Failed(val error: String) : MomUi()
}

class MeetingViewModel(app: Application) : AndroidViewModel(app) {
    private val laporin = app as LaporinApp
    private val repo = laporin.meetings
    private val settings = Settings(app)
    private val enrai = EnraiClient(settings)

    val meetings: StateFlow<List<Meeting>> =
        repo.meetings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Meeting yang sedang dibuka (draf hidup, disimpan berkala). */
    val current = MutableStateFlow<Meeting?>(null)
    val momState = MutableStateFlow<MomUi>(MomUi.Idle)
    val actionItems = MutableStateFlow<List<ActionItem>>(emptyList())
    val elapsedStart = MutableStateFlow<Long?>(null)

    val transcriber = LiveTranscriber(app) { sentence -> appendTranscript(sentence) }
    private val accurate = AccurateRecorder(app)
    val accurateRecording = MutableStateFlow(false)
    val transcribing = MutableStateFlow(false)
    val transcribeError = MutableStateFlow<String?>(null)
    val accurateMode: Boolean get() = settings.sttKey.isNotBlank()

    fun open(id: String?) {
        if (current.value?.id == id && id != null) return
        momState.value = MomUi.Idle
        actionItems.value = emptyList()
        viewModelScope.launch {
            current.value = id?.let { repo.get(it) } ?: Meeting()
        }
    }

    fun update(transform: (Meeting) -> Meeting) {
        val m = current.value ?: return
        current.value = transform(m)
    }

    fun persist() {
        val m = current.value ?: return
        if (m.title.isBlank() && m.transcript.isBlank() && m.notes.isBlank() && m.mom.isBlank()) return
        viewModelScope.launch { current.value = repo.save(m) }
    }

    private fun appendTranscript(sentence: String) {
        update { m ->
            val sep = if (m.transcript.isBlank()) "" else "\n"
            m.copy(transcript = m.transcript + sep + sentence)
        }
        persist()
    }

    fun startRecording() {
        transcribeError.value = null
        elapsedStart.value = System.currentTimeMillis()
        if (accurateMode) {
            try {
                accurate.start(); accurateRecording.value = true
            } catch (e: Exception) {
                transcribeError.value = "Gagal merekam: ${e.message}"; elapsedStart.value = null
            }
        } else transcriber.start()
    }

    fun stopRecording() {
        if (accurateRecording.value) {
            accurateRecording.value = false
            elapsedStart.value = null
            val file = accurate.stop() ?: return
            transcribing.value = true
            viewModelScope.launch {
                try {
                    val m = current.value
                    val hint = listOfNotNull(m?.title, m?.client, m?.project, m?.participants).filter { it.isNotBlank() }.joinToString(", ")
                    val text = AccurateRecorder.transcribe(file, settings.sttKey, hint)
                    if (text.isNotBlank()) appendTranscript(text)
                    file.delete()
                } catch (e: Exception) {
                    transcribeError.value = (e.message ?: e.toString()) + " Rekaman tetap disimpan, tekan Coba Lagi."
                    pendingFile = file
                } finally {
                    transcribing.value = false
                }
            }
            return
        }
        transcriber.stop()
        elapsedStart.value = null
        persist()
    }

    private var pendingFile: java.io.File? = null
    val hasPendingAudio: Boolean get() = pendingFile?.exists() == true

    fun retryTranscription() {
        val file = pendingFile ?: return
        transcribing.value = true
        transcribeError.value = null
        viewModelScope.launch {
            try {
                val text = AccurateRecorder.transcribe(file, settings.sttKey, current.value?.title ?: "")
                if (text.isNotBlank()) appendTranscript(text)
                file.delete(); pendingFile = null
            } catch (e: Exception) {
                transcribeError.value = e.message ?: e.toString()
            } finally {
                transcribing.value = false
            }
        }
    }

    fun generateMom() {
        val m = current.value ?: return
        if (settings.apiKey.isBlank()) { momState.value = MomUi.Failed("Isi kunci API Enrai dulu di Pengaturan"); return }
        if (m.transcript.isBlank() && m.notes.isBlank()) { momState.value = MomUi.Failed("Transkrip dan catatan masih kosong"); return }
        momState.value = MomUi.Loading
        viewModelScope.launch {
            try {
                val content = CommandParser.extractContent(enrai.complete(MomBuilder.requestBody(settings.model, m)))
                val mom = MomBuilder.parse(content)
                actionItems.value = mom.actionItems
                update { it.copy(title = it.title.ifBlank { mom.title }, mom = MomBuilder.format(it.copy(title = it.title.ifBlank { mom.title }), mom)) }
                persist()
                momState.value = MomUi.Idle
            } catch (e: Exception) {
                momState.value = MomUi.Failed(e.message ?: e.toString())
            }
        }
    }

    /** Jadikan action item terpilih sebagai task di klien/proyek meeting ini. */
    fun addActionItemsAsTasks(items: List<ActionItem>) {
        val m = current.value ?: return
        viewModelScope.launch {
            items.forEach { a ->
                laporin.repository.save(
                    Task(client = m.client, project = m.project, title = a.task, dueEpochDay = a.dueEpochDay)
                )
            }
            actionItems.value = actionItems.value - items.toSet()
        }
    }

    val lastDeleted = MutableStateFlow<Meeting?>(null)
    fun deleteMeeting(m: Meeting) = viewModelScope.launch { repo.delete(m); lastDeleted.value = m }
    fun undoDelete() = viewModelScope.launch {
        val m = lastDeleted.value ?: return@launch
        lastDeleted.value = null
        repo.get(m.id)?.let { repo.save(it.copy(deleted = false)) }
    }
    fun clearUndo() { lastDeleted.value = null }

    fun delete() {
        val m = current.value ?: return
        viewModelScope.launch { repo.delete(m); lastDeleted.value = m }
        current.value = null
    }

    override fun onCleared() {
        transcriber.stop()
        super.onCleared()
    }
}
