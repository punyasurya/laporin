package id.laporin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.laporin.LaporinApp
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import id.laporin.report.ReportBuilder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LaporinApp).repository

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
}
