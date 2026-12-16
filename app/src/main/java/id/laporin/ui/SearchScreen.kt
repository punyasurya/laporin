package id.laporin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import id.laporin.data.Meeting
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import id.laporin.report.clientKey
import id.laporin.report.projectKey
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosBackButton
import id.laporin.ui.ios.IosCheckCircle
import id.laporin.ui.ios.IosFootnote
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosType

/** Cari task, meeting, transkrip, dan MoM sekaligus. */
@Composable
fun SearchScreen(
    tasks: List<Task>,
    meetings: List<Meeting>,
    onOpenTask: (Task) -> Unit,
    onToggle: (Task) -> Unit,
    onOpenMeeting: (Meeting) -> Unit,
    onBack: () -> Unit,
) {
    val c = Ios.colors
    var q by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    val terms = q.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    fun matches(vararg fields: String) = terms.isNotEmpty() && terms.all { t -> fields.any { it.lowercase().contains(t) } }
    val foundTasks = tasks.filter { matches(it.title, it.client, it.project) }
        .sortedWith(compareBy<Task> { it.status }.thenByDescending { it.updatedAt })
    val foundMeetings = meetings.filter { matches(it.title, it.client, it.project, it.participants, it.transcript, it.notes, it.mom) }

    IosPage(title = "Cari", leading = { IosBackButton("Task", onBack) }) {
        item(key = "bar") {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().height(40.dp)
                    .clip(RoundedCornerShape(10.dp)).background(c.fill).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = c.secondaryLabel, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                BasicTextField(
                    value = q, onValueChange = { q = it }, singleLine = true,
                    textStyle = IosType.body.copy(color = c.label), cursorBrush = SolidColor(c.blue),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { inner ->
                        Box {
                            if (q.isEmpty()) Text("Task, proyek, klien, isi meeting…", style = IosType.body, color = c.secondaryLabel)
                            inner()
                        }
                    },
                )
            }
        }
        if (terms.isNotEmpty() && foundTasks.isEmpty() && foundMeetings.isEmpty()) {
            item(key = "none") { IosFootnote("Tidak ditemukan hasil untuk “$q”.", Modifier.padding(top = 24.dp), center = true) }
        }
        if (foundTasks.isNotEmpty()) {
            item(key = "tasks") {
                IosSection(header = "Task (${foundTasks.size})") {
                    foundTasks.take(50).forEachIndexed { i, t ->
                        val done = t.status == TaskStatus.DONE
                        IosRow(
                            t.title, subtitle = "${t.clientKey()} · ${t.projectKey()}",
                            titleColor = if (done) c.secondaryLabel else c.label,
                            leading = { IosCheckCircle(done, { onToggle(t) }, color = colorFor(t.clientKey() + t.projectKey())) },
                            divider = i < minOf(foundTasks.size, 50) - 1,
                            onClick = { onOpenTask(t) },
                        )
                    }
                }
            }
        }
        if (foundMeetings.isNotEmpty()) {
            item(key = "meetings") {
                IosSection(header = "Meeting (${foundMeetings.size})") {
                    foundMeetings.forEachIndexed { i, m ->
                        IosRow(
                            m.title.ifBlank { "Meeting tanpa judul" }, subtitle = meetingDateLabel(m),
                            chevron = true, divider = i < foundMeetings.lastIndex, onClick = { onOpenMeeting(m) },
                        )
                    }
                }
            }
        }
    }
}
