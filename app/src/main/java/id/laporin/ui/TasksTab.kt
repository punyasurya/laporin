package id.laporin.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.key
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import id.laporin.ui.ios.IosDeleteConfirm
import id.laporin.ui.ios.SwipeToDelete
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import id.laporin.report.ReportStyle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import id.laporin.report.MISC_PROJECT
import id.laporin.report.NO_CLIENT
import id.laporin.report.clientKey
import id.laporin.report.projectKey
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosBackButton
import id.laporin.ui.ios.IosCheckCircle
import id.laporin.ui.ios.IosFootnote
import id.laporin.ui.ios.IosIconButton
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosSegmented
import id.laporin.ui.ios.IosType
import java.time.LocalDate
import kotlin.math.abs

private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

private val PALETTE = listOf(
    0xFF007AFF, 0xFFFF9500, 0xFF34C759, 0xFFAF52DE, 0xFFFF2D55,
    0xFF5AC8FA, 0xFF5856D6, 0xFFFFB300, 0xFF30B0C7, 0xFFA2845E,
).map { Color(it) }

fun colorFor(name: String): Color = PALETTE[abs(name.lowercase().hashCode()) % PALETTE.size]


/**
 * Tab Task bergaya "lemari arsip": Klien = rak, Proyek = map, Task = isi map.
 * Navigasi bertingkat dengan animasi geser ala iOS dan tombol kembali.
 */
@Composable
fun TasksTab(
    tasks: List<Task>,
    onAdd: (client: String?, project: String?) -> Unit,
    onOpen: (Task) -> Unit,
    onToggle: (Task) -> Unit,
    onDelete: (List<Task>) -> Unit,
    onPin: (Task) -> Unit,
    onSearch: () -> Unit,
    onMic: () -> Unit,
    onTypeCommand: () -> Unit,
    reportStyle: ReportStyle,
    onStyle: (ReportStyle) -> Unit,
) {
    fun toggleClient(name: String) {
        val set = reportStyle.excludedClients
        onStyle(reportStyle.copy(excludedClients = if (name in set) set - name else set + name))
    }
    fun toggleProject(client: String, project: String) {
        val id = ReportStyle.projectId(client, project)
        val set = reportStyle.excludedProjects
        onStyle(reportStyle.copy(excludedProjects = if (id in set) set - id else set + id))
    }
    var pendingDelete by remember { mutableStateOf<Pair<String, List<Task>>?>(null) }
    pendingDelete?.let { (label, items) ->
        IosDeleteConfirm(
            title = "Hapus $label?",
            message = "${items.size} task di dalamnya akan dihapus dari semua HP Anda.",
            onConfirm = { onDelete(items); pendingDelete = null },
            onDismiss = { pendingDelete = null },
        )
    }
    var client by rememberSaveable { mutableStateOf<String?>(null) }
    var project by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = client != null) { if (project != null) project = null else client = null }

    val level = Triple(client, project, if (project != null) 2 else if (client != null) 1 else 0)
    AnimatedContent(
        targetState = level,
        transitionSpec = {
            if (targetState.third > initialState.third) {
                slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 3 }
            } else {
                slideInHorizontally { -it / 3 } togetherWith slideOutHorizontally { it }
            }
        },
        label = "drill",
    ) { (c, p, _) ->
        val bottom: @Composable () -> Unit = {
            BottomActions(onAdd = { onAdd(c?.takeIf { it != NO_CLIENT }, p?.takeIf { it != MISC_PROJECT }) }, onMic = onMic)
        }
        when {
            c == null -> ShelvesPage(
                tasks, onPick = { client = it }, onTypeCommand = onTypeCommand, onSearch = onSearch, bottomBar = bottom,
                onLongPress = { name -> pendingDelete = "rak $name" to tasks.filter { it.clientKey() == name } },
                onPickTask = onOpen,
                isHidden = { it in reportStyle.excludedClients },
            )
            p == null -> FoldersPage(
                c, tasks.filter { it.clientKey() == c },
                onBack = { client = null }, onPick = { project = it }, bottomBar = bottom,
                onLongPress = { name -> pendingDelete = "map $name" to tasks.filter { it.clientKey() == c && it.projectKey() == name } },
                hidden = c in reportStyle.excludedClients,
                onToggleHidden = { toggleClient(c) },
                isProjectHidden = { reportStyle.isHidden(c, it) },
            )
            else -> TasksPage(
                c, p, tasks.filter { it.clientKey() == c && it.projectKey() == p },
                onBack = { project = null }, onOpen = onOpen, onToggle = onToggle, bottomBar = bottom,
                onDelete = { onDelete(listOf(it)) },
                onPin = onPin,
                onDeleteDone = { done -> pendingDelete = "task yang sudah Done" to done },
                isTaskHidden = { it.id in reportStyle.excludedTasks },
                clientHidden = c in reportStyle.excludedClients,
                projectHidden = ReportStyle.projectId(c, p) in reportStyle.excludedProjects,
                onToggleHidden = { toggleProject(c, p) },
            )
        }
    }
}

@Composable
private fun BottomActions(onAdd: () -> Unit, onMic: () -> Unit) {
    val c = Ios.colors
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
}

// ---------------- Level 1: rak per klien ----------------

@Composable
private fun ShelvesPage(
    tasks: List<Task>,
    onPick: (String) -> Unit,
    onTypeCommand: () -> Unit,
    onSearch: () -> Unit,
    bottomBar: @Composable () -> Unit,
    onLongPress: (String) -> Unit,
    onPickTask: (Task) -> Unit,
    isHidden: (String) -> Boolean,
) {
    val c = Ios.colors
    val now = System.currentTimeMillis()
    val today = LocalDate.now().toEpochDay()
    val open = tasks.count { it.status == TaskStatus.ON_PROGRESS }
    val doneWeek = tasks.count { it.status == TaskStatus.DONE && (it.completedAt ?: 0) >= now - WEEK_MS }
    val late = tasks.count { it.status == TaskStatus.ON_PROGRESS && (it.dueEpochDay ?: Long.MAX_VALUE) < today }
    val clients = tasks.groupBy { it.clientKey() }
        .toList()
        .sortedWith(compareBy<Pair<String, List<Task>>> { it.first == NO_CLIENT }.thenBy { it.first.lowercase() })

    IosPage(
        title = "Task",
        trailing = {
            IosIconButton(Icons.Rounded.Search, "Cari", onSearch)
            IosIconButton(Icons.Rounded.Keyboard, "Ketik perintah", onTypeCommand)
        },
        bottomPadding = 16.dp,
        bottomBar = bottomBar,
    ) {
        val pinned = tasks.filter { it.pinned && it.status == TaskStatus.ON_PROGRESS }
        if (pinned.isNotEmpty()) {
            item(key = "pinned") {
                IosSection(header = "Disematkan") {
                    pinned.forEachIndexed { i, t ->
                        IosRow(
                            t.title, subtitle = "${t.clientKey()} · ${t.projectKey()}",
                            leading = { Icon(Icons.Rounded.PushPin, null, tint = c.orange, modifier = Modifier.size(20.dp)) },
                            divider = i < pinned.lastIndex,
                            onClick = { onPickTask(t) },
                        )
                    }
                }
            }
        }
        item(key = "stats") {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Berjalan", open, c.blue, Modifier.weight(1f))
                StatTile("Selesai 7 hari", doneWeek, c.green, Modifier.weight(1f))
                StatTile("Terlambat", late, if (late > 0) c.red else c.secondaryLabel, Modifier.weight(1f))
            }
        }
        if (clients.isEmpty()) {
            item(key = "empty") {
                IosFootnote(
                    "Rak masih kosong.\nTekan tombol mikrofon lalu ucapkan, misalnya: “tambahin task di IAI, proyek IAI Lounge, target besok, redesign halaman login”.",
                    Modifier.padding(top = 40.dp), center = true,
                )
            }
        } else {
            item(key = "hdr") {
                Text(
                    "RAK KLIEN", style = IosType.footnote, color = c.secondaryLabel,
                    modifier = Modifier.padding(start = 32.dp, top = 22.dp, bottom = 2.dp),
                )
            }
            clients.forEach { (name, items) ->
                item(key = "shelf_$name") { ShelfCard(name, items, isHidden(name), { onPick(name) }, { onLongPress(name) }) }
            }
            item(key = "hint") { IosFootnote("Tekan lama sebuah rak untuk menghapusnya.", center = true) }
        }
    }
}

@Composable
private fun StatTile(label: String, value: Int, color: Color, modifier: Modifier) {
    val c = Ios.colors
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(c.cell).padding(12.dp)) {
        Text(value.toString(), style = IosType.title2, color = color)
        Text(label, style = IosType.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Kartu rak: nama klien, ringkasan, lalu deretan "ordner" proyek berdiri di atas papan rak. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun ShelfCard(name: String, tasks: List<Task>, hidden: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val c = Ios.colors
    val projects = tasks.groupBy { it.projectKey() }.toList().sortedBy { it.first.lowercase() }
    val open = tasks.count { it.status == TaskStatus.ON_PROGRESS }
    val accent = colorFor(name)

    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)).background(c.cell)
            .combinedClickable(onClick = onClick, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLongClick() })
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = IosType.headline, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (hidden) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.VisibilityOff, "Disembunyikan dari laporan", tint = c.secondaryLabel, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    if (hidden) "${projects.size} proyek · $open berjalan · tidak masuk laporan" else "${projects.size} proyek · $open berjalan",
                    style = IosType.footnote, color = c.secondaryLabel,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = c.tertiaryLabel, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.height(14.dp))
        // Ordner berdiri di rak; tinggi mengikuti jumlah task aktif.
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            val maxCount = projects.maxOfOrNull { p -> p.second.size }?.coerceAtLeast(1) ?: 1
            projects.take(9).forEach { (pName, pTasks) ->
                val frac = 0.55f + 0.45f * (pTasks.size.toFloat() / maxCount)
                Binder(colorFor(name + pName), frac)
            }
            if (projects.size > 9) {
                Text("+${projects.size - 9}", style = IosType.caption, color = c.secondaryLabel, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        // Papan rak
        Box(
            Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                .background(Brush.verticalGradient(listOf(c.separator, c.fill))),
        )
    }
}

@Composable
private fun Binder(color: Color, heightFrac: Float) {
    Box(
        Modifier.width(20.dp).fillMaxHeight(heightFrac)
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 1.dp, bottomEnd = 1.dp))
            .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.78f)))),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Label punggung ordner + lubang jari
        Box(Modifier.padding(top = 8.dp).width(12.dp).height(10.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.85f)))
        Box(Modifier.offset(y = 26.dp).size(7.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.18f)))
    }
}

// ---------------- Level 2: map proyek ----------------

@Composable
private fun FoldersPage(
    client: String,
    tasks: List<Task>,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
    onLongPress: (String) -> Unit,
    hidden: Boolean,
    onToggleHidden: () -> Unit,
    isProjectHidden: (String) -> Boolean,
) {
    val projects = tasks.groupBy { it.projectKey() }.toList()
        .sortedWith(compareBy<Pair<String, List<Task>>> { it.first == MISC_PROJECT }.thenBy { it.first.lowercase() })

    IosPage(
        title = client,
        leading = { IosBackButton("Task", onBack) },
        trailing = { ReportVisibilityButton(hidden, onToggleHidden) },
        bottomPadding = 16.dp,
        bottomBar = bottomBar,
    ) {
        if (hidden) {
            item(key = "hidden") { HiddenBanner("Klien ini tidak dimasukkan ke laporan. Ketuk ikon mata di kanan atas untuk menampilkannya lagi.") }
        }
        if (projects.isEmpty()) {
            item { IosFootnote("Belum ada proyek di rak ini.", Modifier.padding(top = 40.dp), center = true) }
        }
        projects.chunked(2).forEachIndexed { i, row ->
            item(key = "row_$i") {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    row.forEach { (name, items) ->
                        Folder(name, items, colorFor(client + name), isProjectHidden(name), Modifier.weight(1f), { onPick(name) }, { onLongPress(name) })
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (projects.isNotEmpty()) {
            item(key = "hint") { IosFootnote("Tekan lama sebuah map untuk menghapusnya.", center = true) }
        }
    }
}

/** Map berkas: tab di kiri atas, badan map berwarna, isi nama & progres. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun Folder(name: String, tasks: List<Task>, color: Color, hidden: Boolean, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val open = tasks.count { it.status == TaskStatus.ON_PROGRESS }
    val done = tasks.size - open
    val progress = if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size
    val today = LocalDate.now().toEpochDay()
    val late = tasks.count { it.status == TaskStatus.ON_PROGRESS && (it.dueEpochDay ?: Long.MAX_VALUE) < today }

    Column(modifier.combinedClickable(onClick = onClick, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLongClick() })) {
        Box(
            Modifier.padding(start = 0.dp).width(64.dp).height(12.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(color.copy(alpha = 0.75f)),
        )
        Column(
            Modifier.fillMaxWidth().height(128.dp)
                .shadow(3.dp, RoundedCornerShape(topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
                .clip(RoundedCornerShape(topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
                .background(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.85f))))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    name, style = IosType.headline, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (hidden) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.VisibilityOff, "Disembunyikan dari laporan", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                if (late > 0) "$open berjalan · $late terlambat" else "$open berjalan · $done selesai",
                style = IosType.footnote, color = Color.White.copy(alpha = 0.92f), maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape).background(Color.White))
            }
        }
    }
}

// ---------------- Level 3: isi map (task) ----------------

@Composable
private fun TasksPage(
    client: String,
    project: String,
    tasks: List<Task>,
    onBack: () -> Unit,
    onOpen: (Task) -> Unit,
    onToggle: (Task) -> Unit,
    bottomBar: @Composable () -> Unit,
    onDelete: (Task) -> Unit,
    onDeleteDone: (List<Task>) -> Unit,
    onPin: (Task) -> Unit,
    isTaskHidden: (Task) -> Boolean,
    clientHidden: Boolean,
    projectHidden: Boolean,
    onToggleHidden: () -> Unit,
) {
    val c = Ios.colors
    var filter by rememberSaveable(client, project) { mutableIntStateOf(0) }
    val shown = tasks.filter {
        when (filter) {
            0 -> it.status == TaskStatus.ON_PROGRESS
            1 -> it.status == TaskStatus.DONE
            else -> true
        }
    }.let { list ->
        if (filter == 1) list.sortedByDescending { it.completedAt ?: 0 }
        else list.sortedWith(compareBy<Task> { it.status }.thenByDescending { it.pinned }.thenBy { it.dueEpochDay ?: Long.MAX_VALUE }.thenByDescending { it.createdAt })
    }
    val accent = colorFor(client + project)

    IosPage(
        title = project,
        leading = { IosBackButton(client, onBack) },
        trailing = { ReportVisibilityButton(projectHidden || clientHidden, onToggleHidden) },
        bottomPadding = 16.dp,
        bottomBar = bottomBar,
    ) {
        if (projectHidden || clientHidden) {
            item(key = "hidden") {
                HiddenBanner(
                    if (projectHidden) "Proyek ini tidak dimasukkan ke laporan. Ketuk ikon mata di kanan atas untuk menampilkannya lagi."
                    else "Seluruh klien $client sedang disembunyikan dari laporan. Tampilkan lagi dari halaman klien.",
                )
            }
        }
        item(key = "badge") {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(6.dp))
                Text(
                    "${tasks.count { it.status == TaskStatus.ON_PROGRESS }} berjalan · ${tasks.count { it.status == TaskStatus.DONE }} selesai",
                    style = IosType.subhead, color = c.secondaryLabel, fontWeight = FontWeight.Medium,
                )
            }
        }
        item(key = "seg") {
            IosSegmented(
                listOf("On Progress", "Done", "Semua"), filter, { filter = it },
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                IosFootnote(if (filter == 1) "Belum ada task selesai." else "Map ini kosong. Tambahkan task baru.", Modifier.padding(top = 24.dp), center = true)
            }
        } else {
            item(key = "list") {
                IosSection(modifier = Modifier.padding(top = 0.dp)) {
                    shown.forEachIndexed { i, task ->
                        val done = task.status == TaskStatus.DONE
                        val due = task.dueEpochDay
                        key(task.id) { SwipeToDelete(onDelete = { onDelete(task) }, onPin = { onPin(task) }, pinned = task.pinned) {
                        IosRow(
                            modifier = Modifier.background(c.cell),
                            title = task.title,
                            titleColor = if (done) c.secondaryLabel else c.label,
                            subtitle = if (due != null && !done) dueLabel(due) else null,
                            subtitleColor = if (due != null && isOverdue(due)) c.red else null,
                            leading = { IosCheckCircle(done, { onToggle(task) }, color = accent) },
                            divider = i < shown.lastIndex,
                            trailing = if (task.pinned || isTaskHidden(task)) {
                                {
                                    if (isTaskHidden(task)) Icon(Icons.Rounded.VisibilityOff, "Tidak masuk laporan", tint = c.secondaryLabel, modifier = Modifier.size(16.dp))
                                    if (task.pinned && isTaskHidden(task)) Spacer(Modifier.width(6.dp))
                                    if (task.pinned) Icon(Icons.Rounded.PushPin, "Disematkan", tint = c.orange, modifier = Modifier.size(16.dp))
                                }
                            } else null,
                            onClick = { onOpen(task) },
                        )
                        } }
                    }
                }
            }
            item(key = "swipeHint") {
                IosFootnote("Geser ke kiri untuk menghapus, ke kanan untuk menyematkan.", center = true)
            }
        }
        val doneTasks = tasks.filter { it.status == TaskStatus.DONE }
        if (filter == 1 && doneTasks.isNotEmpty()) {
            item(key = "clearDone") {
                IosSection {
                    IosRow("Hapus semua yang Done (${doneTasks.size})", titleColor = c.red, divider = false, onClick = { onDeleteDone(doneTasks) })
                }
            }
        }
    }
}


/** Tombol mata di kanan atas: tampilkan/sembunyikan dari laporan mingguan. */
@Composable
private fun ReportVisibilityButton(hidden: Boolean, onToggle: () -> Unit) {
    val c = Ios.colors
    IosIconButton(
        if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
        if (hidden) "Tampilkan di laporan" else "Sembunyikan dari laporan",
        onToggle,
        tint = if (hidden) c.secondaryLabel else c.blue,
    )
}

@Composable
private fun HiddenBanner(text: String) {
    val c = Ios.colors
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)).background(c.fill).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.VisibilityOff, null, tint = c.secondaryLabel, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = IosType.footnote, color = c.secondaryLabel)
    }
}
