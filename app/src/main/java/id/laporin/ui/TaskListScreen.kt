package id.laporin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import id.laporin.report.MISC_PROJECT

private val FILTERS = listOf("On Progress", "Done", "Semua")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    tasks: List<Task>,
    onAdd: () -> Unit,
    onOpen: (Task) -> Unit,
    onToggle: (Task) -> Unit,
    onReport: () -> Unit,
    onMic: () -> Unit,
    onTypeCommand: () -> Unit,
    onSettings: () -> Unit,
) {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val shown = tasks.filter {
        when (filter) {
            0 -> it.status == TaskStatus.ON_PROGRESS
            1 -> it.status == TaskStatus.DONE
            else -> true
        }
    }
    val groups = shown.groupBy { groupTitle(it) }.toSortedMap(compareBy { it.lowercase() })

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Laporin") },
                actions = {
                    IconButton(onClick = onTypeCommand) { Icon(Icons.Filled.Keyboard, contentDescription = "Ketik perintah") }
                    IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, contentDescription = "Pengaturan") }
                    IconButton(onClick = onReport) { Icon(Icons.Filled.Share, contentDescription = "Laporan mingguan") }
                },
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FloatingActionButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "Tambah task") }
                ExtendedFloatingActionButton(
                    onClick = onMic,
                    icon = { Icon(Icons.Filled.Mic, null) },
                    text = { Text("Bicara") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = filter) {
                FILTERS.forEachIndexed { i, label ->
                    Tab(selected = filter == i, onClick = { filter = i }, text = { Text(label) })
                }
            }
            if (shown.isEmpty()) {
                Text(
                    "Belum ada task. Tekan Bicara lalu ucapkan, misalnya: tambahin task di IAI, proyek IAI Lounge, target besok, redesign halaman login.",
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                groups.forEach { (title, items) ->
                    item(key = "h_$title") {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                        )
                    }
                    items(items, key = { it.id }) { task -> TaskRow(task, onOpen, onToggle) }
                }
            }
        }
    }
}

private fun groupTitle(t: Task): String {
    val project = t.project.trim().ifEmpty { MISC_PROJECT }
    val client = t.client.trim()
    return if (client.isEmpty()) project else "$client · $project"
}

@Composable
private fun TaskRow(task: Task, onOpen: (Task) -> Unit, onToggle: (Task) -> Unit) {
    val done = task.status == TaskStatus.DONE
    Card(Modifier.fillMaxWidth().clickable { onOpen(task) }) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = done, onCheckedChange = { onToggle(task) })
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
                val due = task.dueEpochDay
                if (due != null && !done) {
                    Text(
                        "Target: ${dueLabel(due)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverdue(due)) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
