package id.laporin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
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
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosAlert
import id.laporin.ui.ios.IosCheckCircle
import id.laporin.ui.ios.IosTextButton
import id.laporin.ui.ios.IosType

/** Menampilkan hasil uraian perintah suara untuk dikonfirmasi sebelum disimpan. */
@Composable
fun VoiceDialog(
    state: VoiceUi,
    onApply: (List<VoiceAction>) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (state is VoiceUi.Idle) return
    val c = Ios.colors
    val heard = when (state) {
        is VoiceUi.Loading -> state.heard
        is VoiceUi.Ready -> state.heard
        is VoiceUi.Failed -> state.heard
        VoiceUi.Idle -> ""
    }
    val actions = (state as? VoiceUi.Ready)?.result?.actions.orEmpty()
    val selected = remember(state) { mutableStateListOf<Int>().apply { addAll(actions.indices) } }

    IosAlert(
        title = "Perintah Suara",
        onDismiss = onDismiss,
        confirm = {
            when (state) {
                is VoiceUi.Ready -> IosTextButton(
                    "Simpan", { onApply(selected.sorted().map { actions[it] }) },
                    enabled = selected.isNotEmpty(), bold = true,
                )
                is VoiceUi.Failed -> IosTextButton("Coba Lagi", onRetry, bold = true)
                else -> {}
            }
        },
        dismiss = { IosTextButton("Batal", onDismiss) },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("“$heard”", fontStyle = FontStyle.Italic, style = IosType.subhead, color = c.secondaryLabel)
            when (state) {
                is VoiceUi.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = c.blue, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Memahami perintah…", style = IosType.body, color = c.label)
                }
                is VoiceUi.Failed -> Text(state.error, style = IosType.subhead, color = c.red)
                is VoiceUi.Ready -> {
                    if (state.result.message.isNotBlank()) Text(state.result.message, style = IosType.footnote, color = c.secondaryLabel)
                    if (actions.isEmpty()) Text("Tidak ada aksi yang bisa dilakukan. Coba ucapkan ulang.", style = IosType.body, color = c.label)
                    actions.forEachIndexed { i, a ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
                            IosCheckCircle(i in selected, { if (i in selected) selected.remove(i) else selected.add(i) })
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(headline(a), style = IosType.body, color = c.label)
                                Text(detail(a), style = IosType.footnote, color = c.secondaryLabel)
                            }
                        }
                    }
                }
                VoiceUi.Idle -> {}
            }
        }
    }
}

private fun headline(a: VoiceAction): String = when (a) {
    is VoiceAction.Add -> a.title
    is VoiceAction.SetStatus -> a.task.title
}

private fun detail(a: VoiceAction): String = when (a) {
    is VoiceAction.Add -> buildString {
        append(if (a.status == TaskStatus.DONE) "Task baru · Done" else "Task baru")
        val where = listOf(a.client, a.project.ifBlank { MISC_PROJECT }).filter { it.isNotBlank() }.joinToString(" · ")
        append(" · ").append(where)
        a.dueEpochDay?.let { append(" · target ").append(formatDate(it)) }
    }
    is VoiceAction.SetStatus -> if (a.status == TaskStatus.DONE) "Tandai selesai" else "Buka lagi (On Progress)"
}
