package id.laporin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import id.laporin.ai.VoiceAction
import id.laporin.data.TaskStatus
import id.laporin.report.MISC_PROJECT

/** Menampilkan hasil uraian perintah suara untuk dikonfirmasi sebelum disimpan. */
@Composable
fun VoiceDialog(
    state: VoiceUi,
    onApply: (List<VoiceAction>) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (state is VoiceUi.Idle) return
    val heard = when (state) {
        is VoiceUi.Loading -> state.heard
        is VoiceUi.Ready -> state.heard
        is VoiceUi.Failed -> state.heard
        VoiceUi.Idle -> ""
    }
    val actions = (state as? VoiceUi.Ready)?.result?.actions.orEmpty()
    val selected = remember(state) { mutableStateListOf(*actions.indices.toList().toTypedArray()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Perintah suara") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("“$heard”", fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium)
                when (state) {
                    is VoiceUi.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator()
                        Text("  Memahami perintah…")
                    }
                    is VoiceUi.Failed -> Text(state.error, color = MaterialTheme.colorScheme.error)
                    is VoiceUi.Ready -> {
                        if (state.result.message.isNotBlank()) Text(state.result.message, style = MaterialTheme.typography.bodySmall)
                        if (actions.isEmpty()) Text("Tidak ada aksi yang bisa dilakukan. Coba ucapkan ulang.")
                        actions.forEachIndexed { i, a ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = i in selected, onCheckedChange = { if (it) selected.add(i) else selected.remove(i) })
                                Text(describe(a), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    VoiceUi.Idle -> {}
                }
            }
        },
        confirmButton = {
            when (state) {
                is VoiceUi.Ready -> TextButton(
                    enabled = selected.isNotEmpty(),
                    onClick = { onApply(selected.sorted().map { actions[it] }) },
                ) { Text("Simpan") }
                is VoiceUi.Failed -> TextButton(onClick = onRetry) { Text("Coba lagi") }
                else -> {}
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

private fun describe(a: VoiceAction): String = when (a) {
    is VoiceAction.Add -> buildString {
        append(if (a.status == TaskStatus.DONE) "Tambah (Done): " else "Tambah: ")
        append(a.title)
        val where = listOf(a.client, a.project.ifBlank { MISC_PROJECT }).filter { it.isNotBlank() }.joinToString(" · ")
        append("\n").append(where)
        a.dueEpochDay?.let { append(" · target ").append(formatDate(it)) }
    }
    is VoiceAction.SetStatus ->
        (if (a.status == TaskStatus.DONE) "Tandai selesai: " else "Buka lagi: ") + a.task.title
}
