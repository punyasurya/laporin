package id.laporin.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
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
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosField
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosSegmented
import id.laporin.ui.ios.IosTextButton
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditScreen(
    original: Task?,
    prefillClient: String = "",
    prefillProject: String = "",
    prefillDue: Long? = null,
    clientSuggestions: List<String>,
    projectSuggestions: (String) -> List<String>,
    onSave: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onBack: () -> Unit,
    hiddenFromReport: (String) -> Boolean = { false },
    parentHidden: (client: String, project: String) -> Boolean = { _, _ -> false },
    onHiddenChange: (taskId: String, hidden: Boolean) -> Unit = { _, _ -> },
) {
    val c = Ios.colors
    var client by remember { mutableStateOf(original?.client ?: prefillClient) }
    var project by remember { mutableStateOf(original?.project ?: prefillProject) }
    var title by remember { mutableStateOf(original?.title ?: "") }
    var status by remember { mutableStateOf(original?.status ?: TaskStatus.ON_PROGRESS) }
    var due by remember { mutableStateOf(if (original != null) original.dueEpochDay else prefillDue) }
    var showPicker by remember { mutableStateOf(false) }
    var pinned by remember { mutableStateOf(original?.pinned ?: false) }
    var inReport by remember { mutableStateOf(original?.let { !hiddenFromReport(it.id) } ?: true) }

    val save = {
        val base = original ?: Task(title = title)
        onHiddenChange(base.id, !inReport)
        val completedAt = when {
            status == TaskStatus.DONE && base.status != TaskStatus.DONE -> System.currentTimeMillis()
            status == TaskStatus.DONE -> base.completedAt ?: System.currentTimeMillis()
            else -> null
        }
        onSave(
            base.copy(
                client = client.trim(), project = project.trim(), title = title.trim(),
                status = status, dueEpochDay = due, completedAt = completedAt, pinned = pinned,
            )
        )
    }

    IosPage(
        title = if (original == null) "Task Baru" else "Detail Task",
        leading = { IosTextButton("Batal", onBack) },
        trailing = { IosTextButton("Simpan", save, enabled = title.isNotBlank(), bold = true) },
    ) {
        item {
            IosSection(footer = "Tulis singkat dengan gaya laporan, mis. “Perbaikan halaman login”.") {
                IosField(title, { title = it }, "Judul task", singleLine = false, minLines = 2, divider = false)
            }
        }
        item {
            IosSection(header = "Klien") {
                IosField(client, { client = it }, "mis. IAI", divider = false)
            }
            SuggestionPills(clientSuggestions, selected = client) { client = it }
        }
        item {
            IosSection(header = "Proyek", footer = if (projectSuggestions(client).isEmpty()) "Kosongkan untuk masuk ke “Lain-lain”." else null) {
                IosField(project, { project = it }, "mis. IAI Lounge", divider = false)
            }
            SuggestionPills(projectSuggestions(client), selected = project) { project = it }
        }
        item {
            IosSection(header = "Status") {
                IosSegmented(
                    listOf("On Progress", "Done"),
                    if (status == TaskStatus.DONE) 1 else 0,
                    { status = if (it == 1) TaskStatus.DONE else TaskStatus.ON_PROGRESS },
                    Modifier.padding(12.dp),
                )
            }
        }
        item { androidx.compose.foundation.layout.Column {
            IosSection {
                id.laporin.ui.ios.IosSwitchRow("Sematkan di atas", pinned, { pinned = it })
                id.laporin.ui.ios.IosSwitchRow("Masukkan ke laporan", inReport, { inReport = it }, divider = false)
            }
            val parentOff = parentHidden(
                client.trim().ifBlank { id.laporin.report.NO_CLIENT },
                project.trim().ifBlank { id.laporin.report.MISC_PROJECT },
            )
            if (parentOff && inReport) {
                id.laporin.ui.ios.IosFootnote(
                    "Klien atau proyek task ini sedang disembunyikan, jadi task ini tetap tidak muncul di laporan.",
                    Modifier.padding(horizontal = 32.dp, vertical = 6.dp),
                )
            }
        } }
        item {
            IosSection(header = "Target selesai") {
                IosRow(
                    "Tanggal", value = due?.let { formatDate(it) } ?: "Tidak ada", chevron = true,
                    divider = due != null, onClick = { showPicker = true },
                )
                if (due != null) IosRow("Hapus tanggal", titleColor = c.red, divider = false, onClick = { due = null })
            }
            val today = LocalDate.now().toEpochDay()
            val quick = linkedMapOf("Hari ini" to today, "Besok" to today + 1, "Lusa" to today + 2, "Minggu depan" to today + 7)
            SuggestionPills(quick.keys.toList(), selected = quick.entries.firstOrNull { it.value == due }?.key) { due = quick[it] }
        }
        if (original != null) {
            item {
                IosSection {
                    IosRow("Hapus Task", titleColor = c.red, divider = false, onClick = { onDelete(original) })
                }
            }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = epochDayToPickerMillis(due ?: LocalDate.now().toEpochDay())
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            colors = DatePickerDefaults.colors(containerColor = c.cell),
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { due = pickerMillisToEpochDay(it) }
                    showPicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Batal") } },
        ) { DatePicker(state, colors = DatePickerDefaults.colors(containerColor = c.cell), showModeToggle = false) }
    }
}
