package id.laporin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import id.laporin.report.MISC_PROJECT
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosCheckCircle
import id.laporin.ui.ios.IosFootnote
import id.laporin.ui.ios.IosIconButton
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosSegmented
import id.laporin.ui.ios.IosType

@Composable
fun TasksTab(
    tasks: List<Task>,
    onAdd: () -> Unit,
    onOpen: (Task) -> Unit,
    onToggle: (Task) -> Unit,
    onMic: () -> Unit,
    onTypeCommand: () -> Unit,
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
    val c = Ios.colors

    IosPage(
        title = "Task",
        trailing = { IosIconButton(Icons.Rounded.Keyboard, "Ketik perintah", onTypeCommand) },
        bottomPadding = 16.dp,
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().background(c.background).padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.clip(CircleShape).clickable(onClick = onAdd).padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AddCircle, null, tint = c.blue, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Task Baru", style = IosType.headline, color = c.blue)
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(56.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(c.blue).clickable(onClick = onMic),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Mic, "Bicara", tint = Color.White, modifier = Modifier.size(28.dp)) }
            }
        },
    ) {
        item(key = "seg") {
            IosSegmented(
                listOf("On Progress", "Done", "Semua"), filter, { filter = it },
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                IosFootnote(
                    if (tasks.isEmpty()) "Belum ada task.\nTekan tombol mikrofon lalu ucapkan, misalnya: “tambahin task di IAI, proyek IAI Lounge, target besok, redesign halaman login”."
                    else "Tidak ada task di sini.",
                    Modifier.padding(top = 48.dp), center = true,
                )
            }
        }
        groups.forEach { (title, items) ->
            item(key = "g_$title") {
                IosSection(header = title) {
                    items.forEachIndexed { i, task -> TaskRow(task, i < items.lastIndex, onOpen, onToggle) }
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
private fun TaskRow(task: Task, divider: Boolean, onOpen: (Task) -> Unit, onToggle: (Task) -> Unit) {
    val c = Ios.colors
    val done = task.status == TaskStatus.DONE
    val due = task.dueEpochDay
    IosRow(
        title = task.title,
        titleColor = if (done) c.secondaryLabel else c.label,
        subtitle = if (due != null && !done) dueLabel(due) else null,
        subtitleColor = if (due != null && isOverdue(due)) c.red else null,
        leading = { IosCheckCircle(done, { onToggle(task) }) },
        divider = divider,
        onClick = { onOpen(task) },
    )
}

