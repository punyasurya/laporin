package id.laporin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import id.laporin.ui.ios.SwipeToDelete
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.laporin.data.Meeting
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosFilledButton
import id.laporin.ui.ios.IosFootnote
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val meetingFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy · HH.mm", Locale("id", "ID"))

fun meetingDateLabel(m: Meeting): String =
    Instant.ofEpochMilli(m.startedAt).atZone(ZoneId.systemDefault()).format(meetingFmt)

@Composable
fun MeetingsTab(meetings: List<Meeting>, onNew: () -> Unit, onOpen: (Meeting) -> Unit, onDelete: (Meeting) -> Unit) {
    val c = Ios.colors
    IosPage(
        title = "Meeting",
        bottomPadding = 16.dp,
        bottomBar = {
            IosFilledButton(
                "Mulai Meeting Baru", onNew, color = c.red, icon = Icons.Rounded.FiberManualRecord,
                modifier = Modifier.fillMaxWidth().background(c.background).padding(horizontal = 16.dp, vertical = 10.dp),
            )
        },
    ) {
        if (meetings.isEmpty()) {
            item {
                IosFootnote(
                    "Belum ada catatan meeting.\nTekan “Mulai Meeting Baru”, taruh HP di meja, lalu Laporin akan mentranskrip dan menyusun MoM untuk Anda.",
                    Modifier.padding(top = 48.dp), center = true,
                )
            }
        } else {
            item {
                IosSection {
                    meetings.forEachIndexed { i, m ->
                        val where = listOf(m.client, m.project).filter { it.isNotBlank() }.joinToString(" · ")
                        key(m.id) { SwipeToDelete(onDelete = { onDelete(m) }) {
                        IosRow(
                            modifier = Modifier.background(c.cell),
                            title = m.title.ifBlank { "Meeting tanpa judul" },
                            subtitle = listOf(meetingDateLabel(m), where).filter { it.isNotBlank() }.joinToString("\n"),
                            value = if (m.mom.isNotBlank()) "MoM" else null,
                            chevron = true,
                            divider = i < meetings.lastIndex,
                            onClick = { onOpen(m) },
                        )
                        } }
                    }
                }
            }
            item { IosFootnote("Geser meeting ke kiri untuk menghapus.", center = true) }
        }
    }
}
