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
import id.laporin.report.ReportBuilder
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
    fun delete(task: Task) = viewModelScope.launch { repo.delete(task) }
    fun toggleDone(task: Task) = viewModelScope.launch {
        repo.setStatus(task, if (task.status == TaskStatus.DONE) TaskStatus.ON_PROGRESS else TaskStatus.DONE)
    }

    fun buildReport(): String = ReportBuilder.build(tasks.value)

    fun clients(): List<String> = tasks.value.map { it.client.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    fun projects(client: String): List<String> = tasks.value
        .filter { client.isBlank() || it.client.trim().equals(client.trim(), ignoreCase = true) }
        .map { it.project.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

    /** Kirim teks perintah (hasil dikte atau ketikan) ke Enrai untuk diurai jadi aksi. */
    fun processCommand(text: String) {
        if (text.isBlank()) return
        voice.value = VoiceUi.Loading(text)
        viewModelScope.launch {
            voice.value = try {
                val all = repo.all()
                val body = CommandParser.requestBody(
                    settings.model, CommandParser.systemPrompt(LocalDate.now(), all), text,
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
}
