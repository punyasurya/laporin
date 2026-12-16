package id.laporin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.laporin.LaporinApp
import id.laporin.ai.CommandParser
import id.laporin.ai.EnraiClient
import id.laporin.ai.ParseResult
import id.laporin.ai.Settings
import id.laporin.ai.VoiceAction
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import id.laporin.importer.ProjTreeImport
import id.laporin.importer.ProjTreeItem
import id.laporin.report.ReportBuilder
import id.laporin.report.ReportStyle
import id.laporin.report.ReportStyleStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed class VoiceUi {
    data object Idle : VoiceUi()
    data class Loading(val heard: String) : VoiceUi()
    data class Ready(val heard: String, val result: ParseResult) : VoiceUi()
    data class Failed(val heard: String, val error: String) : VoiceUi()
}

class TaskViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LaporinApp).repository
    val settings = Settings(app)
    private val enrai = EnraiClient(settings)

    val voice = MutableStateFlow<VoiceUi>(VoiceUi.Idle)

    val tasks: StateFlow<List<Task>> =
        repo.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(task: Task) = viewModelScope.launch { repo.save(task) }
    /** Task terakhir yang dihapus, untuk tombol "Urungkan". */
    val lastDeleted = MutableStateFlow<List<Task>?>(null)

    fun delete(task: Task) = deleteMany(listOf(task))
    fun deleteMany(tasks: List<Task>) = viewModelScope.launch {
        tasks.forEach { repo.delete(it) }
        lastDeleted.value = tasks
    }
    fun undoDelete() = viewModelScope.launch {
        val items = lastDeleted.value ?: return@launch
        lastDeleted.value = null
        items.forEach { t -> repo.get(t.id)?.let { repo.save(it.copy(deleted = false)) } }
    }
    fun clearUndo() { lastDeleted.value = null }

    fun togglePin(task: Task) = viewModelScope.launch { repo.save(task.copy(pinned = !task.pinned)) }

    // ---- Riwayat laporan ----
    private val reportRepo = (app as LaporinApp).reports
    val reportHistory = reportRepo.reports.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun recordReport(text: String) = viewModelScope.launch {
        if (text.isBlank()) return@launch
        val last = reportHistory.value.firstOrNull()
        if (last != null && last.text == text && System.currentTimeMillis() - last.sentAt < 60 * 60 * 1000) return@launch
        reportRepo.save(id.laporin.data.ReportLog(text = text))
    }
    fun deleteReport(r: id.laporin.data.ReportLog) = viewModelScope.launch { reportRepo.delete(r) }
    fun toggleDone(task: Task) = viewModelScope.launch {
        repo.setStatus(task, if (task.status == TaskStatus.DONE) TaskStatus.ON_PROGRESS else TaskStatus.DONE)
    }

    private val styleStore = ReportStyleStore(app)
    val reportStyle = MutableStateFlow(styleStore.load())
    fun updateStyle(style: ReportStyle) { reportStyle.value = style; styleStore.save(style) }

    fun buildReport(style: ReportStyle = reportStyle.value): String = ReportBuilder.build(tasks.value, style = style)

    fun clients(): List<String> = tasks.value.map { it.client.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    fun projects(client: String): List<String> = tasks.value
        .filter { client.isBlank() || it.client.trim().equals(client.trim(), ignoreCase = true) }
        .map { it.project.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

    /** Kirim teks perintah (hasil dikte atau ketikan) ke Enrai untuk diurai jadi aksi. */
    /** Kata yang sering dipakai, supaya pengenal suara lebih peka (mis. "task", nama proyek). */
    fun biasingWords(): List<String> =
        (CommandParser.COMMON_WORDS + clients() + tasks.value.map { it.project.trim() }.filter { it.isNotEmpty() }.distinct())
            .distinct().take(100)

    fun processCommand(text: String, alternatives: List<String> = emptyList()) {
        if (text.isBlank()) return
        voice.value = VoiceUi.Loading(text)
        viewModelScope.launch {
            voice.value = try {
                val all = repo.all()
                val body = CommandParser.requestBody(
                    settings.model, CommandParser.systemPrompt(LocalDate.now(), all),
                    CommandParser.userMessage(text, alternatives),
                )
                val content = CommandParser.extractContent(enrai.complete(body))
                VoiceUi.Ready(text, CommandParser.parse(content, all))
            } catch (e: Exception) {
                VoiceUi.Failed(text, e.message ?: e.toString())
            }
        }
    }

    fun applyActions(actions: List<VoiceAction>) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        actions.forEach { a ->
            when (a) {
                is VoiceAction.Add -> repo.save(
                    Task(
                        client = a.client, project = a.project, title = a.title,
                        dueEpochDay = a.dueEpochDay, status = a.status,
                        completedAt = if (a.status == TaskStatus.DONE) now else null,
                    )
                )
                is VoiceAction.SetStatus -> repo.get(a.task.id)?.let { repo.setStatus(it, a.status) }
            }
        }
        voice.value = VoiceUi.Idle
    }

    fun dismissVoice() { voice.value = VoiceUi.Idle }

    // ---- Impor dari ProjTree ----
    val importPreview = MutableStateFlow<List<ProjTreeItem>?>(null)
    val importMessage = MutableStateFlow<String?>(null)

    fun readImport(text: String) {
        try {
            val items = ProjTreeImport.parse(text)
            if (items.isEmpty()) importMessage.value = "File tidak berisi catatan."
            else importPreview.value = items
        } catch (e: Exception) {
            importMessage.value = "Gagal membaca file: ${e.message ?: e}"
        }
    }

    fun confirmImport(onlyOpen: Boolean) {
        val items = importPreview.value ?: return
        importPreview.value = null
        viewModelScope.launch {
            val chosen = if (onlyOpen) items.filter { !it.isDone } else items
            chosen.forEach { item ->
                val existing = repo.get(ProjTreeImport.ID_PREFIX + item.id)
                repo.save(ProjTreeImport.toTask(item, existing))
            }
            importMessage.value = "${chosen.size} task berhasil diimpor dari ProjTree."
        }
    }

    fun cancelImport() { importPreview.value = null }
    fun clearImportMessage() { importMessage.value = null }
}
