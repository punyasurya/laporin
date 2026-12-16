package id.laporin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import id.laporin.report.clientKey
import id.laporin.report.projectKey
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosCheckCircle
import id.laporin.ui.ios.IosFootnote
import id.laporin.ui.ios.IosIconButton
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosTextButton
import id.laporin.ui.ios.IosType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID = Locale("id", "ID")
private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", ID)
private val dayFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM", ID)
private val WEEKDAYS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

private fun Task.completedDay(zone: ZoneId): Long? =
    completedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toEpochDay() }

/** Kalender bulanan ala app Calendar iOS: titik biru = target, titik hijau = selesai. */
@Composable
fun CalendarTab(
    tasks: List<Task>,
    onOpen: (Task) -> Unit,
    onToggle: (Task) -> Unit,
    onAddOn: (Long) -> Unit,
) {
    val c = Ios.colors
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    var selectedDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var monthStart by rememberSaveable { mutableLongStateOf(today.withDayOfMonth(1).toEpochDay()) }
    val month = YearMonth.from(LocalDate.ofEpochDay(monthStart))

    val dueByDay = tasks.filter { it.status == TaskStatus.ON_PROGRESS && it.dueEpochDay != null }.groupBy { it.dueEpochDay!! }
    val doneByDay = tasks.filter { it.status == TaskStatus.DONE }.mapNotNull { t -> t.completedDay(zone)?.let { it to t } }
        .groupBy({ it.first }, { it.second })

    IosPage(
        title = "Kalender",
        trailing = {
            IosTextButton("Hari Ini", {
                selectedDay = today.toEpochDay(); monthStart = today.withDayOfMonth(1).toEpochDay()
            })
        },
    ) {
        item(key = "month") {
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp)).background(c.cell).padding(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        month.atDay(1).format(monthFmt).replaceFirstChar { it.titlecase(ID) },
                        style = IosType.title3, color = c.label, modifier = Modifier.weight(1f).padding(start = 4.dp),
                    )
                    IosIconButton(Icons.AutoMirrored.Rounded.ArrowBackIos, "Bulan sebelumnya", {
                        monthStart = month.minusMonths(1).atDay(1).toEpochDay()
                    })
                    IosIconButton(Icons.AutoMirrored.Rounded.ArrowForwardIos, "Bulan berikutnya", {
                        monthStart = month.plusMonths(1).atDay(1).toEpochDay()
                    })
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    WEEKDAYS.forEach {
                        Text(it, style = IosType.caption, color = c.secondaryLabel, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(4.dp))
                val leading = month.atDay(1).dayOfWeek.value - 1 // Senin = 0
                val cells = leading + month.lengthOfMonth()
                val rows = (cells + 6) / 7
                for (r in 0 until rows) {
                    Row {
                        for (col in 0 until 7) {
                            val idx = r * 7 + col
                            val dayNum = idx - leading + 1
                            Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                                if (dayNum in 1..month.lengthOfMonth()) {
                                    val date = month.atDay(dayNum)
                                    val epoch = date.toEpochDay()
                                    DayCell(
                                        day = dayNum,
                                        selected = epoch == selectedDay,
                                        isToday = date == today,
                                        hasDue = dueByDay.containsKey(epoch),
                                        overdue = epoch < today.toEpochDay() && dueByDay.containsKey(epoch),
                                        hasDone = doneByDay.containsKey(epoch),
                                        onClick = { selectedDay = epoch },
                                    )
                                }
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 6.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(c.blue); Text(" Target  ", style = IosType.caption, color = c.secondaryLabel)
                    Dot(c.red); Text(" Lewat target  ", style = IosType.caption, color = c.secondaryLabel)
                    Dot(c.green); Text(" Selesai", style = IosType.caption, color = c.secondaryLabel)
                }
            }
        }

        val due = dueByDay[selectedDay].orEmpty()
        val done = doneByDay[selectedDay].orEmpty()
        item(key = "dayTitle") {
            Text(
                LocalDate.ofEpochDay(selectedDay).format(dayFmt).replaceFirstChar { it.titlecase(ID) },
                style = IosType.headline, color = c.label,
                modifier = Modifier.padding(start = 32.dp, top = 22.dp),
            )
        }
        if (due.isEmpty() && done.isEmpty()) {
            item(key = "none") { IosFootnote("Tidak ada task di tanggal ini.", Modifier.padding(start = 0.dp)) }
        }
        if (due.isNotEmpty()) {
            item(key = "due") {
                IosSection(header = "Target selesai") {
                    due.forEachIndexed { i, t -> DayTaskRow(t, i < due.lastIndex, onOpen, onToggle) }
                }
            }
        }
        if (done.isNotEmpty()) {
            item(key = "done") {
                IosSection(header = "Diselesaikan") {
                    done.forEachIndexed { i, t -> DayTaskRow(t, i < done.lastIndex, onOpen, onToggle) }
                }
            }
        }
        item(key = "add") {
            IosSection {
                IosRow("Tambah task dengan target tanggal ini", titleColor = c.blue, divider = false, onClick = { onAddOn(selectedDay) })
            }
        }
    }
}

@Composable
private fun Dot(color: Color) = Box(Modifier.size(6.dp).clip(CircleShape).background(color))

@Composable
private fun DayCell(day: Int, selected: Boolean, isToday: Boolean, hasDue: Boolean, overdue: Boolean, hasDone: Boolean, onClick: () -> Unit) {
    val c = Ios.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(
                when {
                    selected && isToday -> c.red
                    selected -> c.label
                    else -> Color.Transparent
                }
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.toString(),
                style = IosType.body.copy(fontWeight = if (isToday || selected) FontWeight.SemiBold else FontWeight.Normal),
                color = when {
                    selected -> c.cell
                    isToday -> c.red
                    else -> c.label
                },
            )
        }
        Row(Modifier.height(8.dp).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (hasDue) Dot(if (overdue) c.red else c.blue)
            if (hasDone) Dot(c.green)
        }
    }
}

@Composable
private fun DayTaskRow(t: Task, divider: Boolean, onOpen: (Task) -> Unit, onToggle: (Task) -> Unit) {
    val c = Ios.colors
    val done = t.status == TaskStatus.DONE
    IosRow(
        title = t.title,
        titleColor = if (done) c.secondaryLabel else c.label,
        subtitle = "${t.clientKey()} · ${t.projectKey()}",
        leading = { IosCheckCircle(done, { onToggle(t) }, color = colorFor(t.clientKey() + t.projectKey())) },
        divider = divider,
        onClick = { onOpen(t) },
    )
}

