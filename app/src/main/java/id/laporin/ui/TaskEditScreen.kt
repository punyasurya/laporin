package id.laporin.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditScreen(
    original: Task?,
    clientSuggestions: List<String>,
    projectSuggestions: (String) -> List<String>,
    onSave: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onBack: () -> Unit,
) {
    var client by remember { mutableStateOf(original?.client ?: "") }
    var project by remember { mutableStateOf(original?.project ?: "") }
    var title by remember { mutableStateOf(original?.title ?: "") }
    var status by remember { mutableStateOf(original?.status ?: TaskStatus.ON_PROGRESS) }
    var due by remember { mutableStateOf(original?.dueEpochDay) }
    var showPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (original == null) "Task baru" else "Ubah task") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
                },
                actions = {
                    if (original != null) {
                        IconButton(onClick = { onDelete(original) }) { Icon(Icons.Filled.Delete, "Hapus") }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(client, { client = it }, label = { Text("Klien (mis. IAI)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Suggestions(clientSuggestions.filter { it != client }) { client = it }

            OutlinedTextField(project, { project = it }, label = { Text("Proyek (kosong = Lain-lain)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Suggestions(projectSuggestions(client).filter { it != project }) { project = it }

            OutlinedTextField(title, { title = it }, label = { Text("Task") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Text("Status", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(status == TaskStatus.ON_PROGRESS, { status = TaskStatus.ON_PROGRESS }, label = { Text("On Progress") })
                FilterChip(status == TaskStatus.DONE, { status = TaskStatus.DONE }, label = { Text("Done") })
            }

            Text("Target selesai", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showPicker = true }) {
                    Text(due?.let { formatDate(it) } ?: "Pilih tanggal")
                }
                if (due != null) TextButton(onClick = { due = null }) { Text("Hapus") }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val today = LocalDate.now().toEpochDay()
                SuggestionChip({ due = today }, label = { Text("Hari ini") })
                SuggestionChip({ due = today + 1 }, label = { Text("Besok") })
                SuggestionChip({ due = today + 7 }, label = { Text("Minggu depan") })
            }

            Spacer(Modifier.height(8.dp))
            Button(
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val base = original ?: Task(title = title)
                    val completedAt = when {
                        status == TaskStatus.DONE && base.status != TaskStatus.DONE -> System.currentTimeMillis()
                        status == TaskStatus.DONE -> base.completedAt ?: System.currentTimeMillis()
                        else -> null
                    }
                    onSave(
                        base.copy(
                            client = client.trim(), project = project.trim(), title = title.trim(),
                            status = status, dueEpochDay = due, completedAt = completedAt,
                        )
                    )
                },
            ) { Text("Simpan") }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = epochDayToPickerMillis(due ?: LocalDate.now().toEpochDay())
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { due = pickerMillisToEpochDay(it) }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Batal") } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun Suggestions(items: List<String>, onPick: (String) -> Unit) {
    if (items.isEmpty()) return
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.take(10).forEach { SuggestionChip({ onPick(it) }, label = { Text(it) }) }
    }
}
