package id.laporin.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import id.laporin.ai.ActionItem
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosBackButton
import id.laporin.ui.ios.IosCheckCircle
import id.laporin.ui.ios.IosField
import id.laporin.ui.ios.IosFilledButton
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosTintedButton
import id.laporin.ui.ios.IosType
import kotlinx.coroutines.delay

@Composable
fun MeetingScreen(vm: MeetingViewModel, onBack: () -> Unit) {
    val c = Ios.colors
    val context = LocalContext.current
    val meeting by vm.current.collectAsState()
    val liveListening by vm.transcriber.listening.collectAsState()
    val accurateRecording by vm.accurateRecording.collectAsState()
    val transcribing by vm.transcribing.collectAsState()
    val transcribeError by vm.transcribeError.collectAsState()
    val listening = liveListening || accurateRecording
    val partial by vm.transcriber.partial.collectAsState()
    val recError by vm.transcriber.error.collectAsState()
    val momState by vm.momState.collectAsState()
    val actionItems by vm.actionItems.collectAsState()
    val startedAt by vm.elapsedStart.collectAsState()

    // Layar tetap menyala selama merekam (pengenal suara hanya jalan saat app di depan).
    val view = LocalView.current
    DisposableEffect(listening) {
        view.keepScreenOn = listening
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(Unit) { onDispose { vm.stopRecording(); vm.persist() } }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.startRecording()
    }
    val toggleRecording = {
        if (listening) vm.stopRecording()
        else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.startRecording()
        else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    val m = meeting ?: return
    IosPage(
        title = m.title.ifBlank { "Meeting Baru" },
        leading = { IosBackButton("Meeting") { onBack() } },
    ) {
        item {
            Recorder(
                listening, startedAt,
                partial = if (accurateRecording) "Mode akurat: transkrip muncul setelah rekaman dihentikan." else partial,
                error = transcribeError ?: recError,
                onToggle = toggleRecording,
                busy = transcribing,
                onRetry = if (vm.hasPendingAudio && !transcribing) ({ vm.retryTranscription() }) else null,
            )
        }
        item {
            IosSection(header = "Info") {
                IosField(m.title, { v -> vm.update { it.copy(title = v) } }, "Judul meeting")
                IosField(m.client, { v -> vm.update { it.copy(client = v) } }, "Klien, mis. IAI")
                IosField(m.project, { v -> vm.update { it.copy(project = v) } }, "Proyek, mis. IAI Lounge")
                IosField(m.participants, { v -> vm.update { it.copy(participants = v) } }, "Peserta, mis. Surya, Budi", divider = false)
            }
        }
        item {
            IosSection(header = "Transkrip", footer = "Ditulis otomatis saat merekam. Perbaiki bila ada yang salah dengar.") {
                IosField(m.transcript, { v -> vm.update { it.copy(transcript = v) } }, "Belum ada transkrip.", singleLine = false, minLines = 4, divider = false)
            }
        }
        item {
            IosSection(header = "Catatan tambahan") {
                IosField(m.notes, { v -> vm.update { it.copy(notes = v) } }, "Poin penting yang ingin dimasukkan ke MoM", singleLine = false, minLines = 2, divider = false)
            }
        }
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (val s = momState) {
                    is MomUi.Loading -> Row(
                        Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = c.blue, strokeWidth = 2.dp)
                        Text("  Menyusun MoM…", style = IosType.body, color = c.secondaryLabel)
                    }
                    else -> {
                        IosFilledButton(
                            if (m.mom.isBlank()) "Buat MoM dengan AI" else "Susun Ulang MoM",
                            { vm.stopRecording(); vm.generateMom() },
                            icon = Icons.Rounded.AutoAwesome,
                        )
                        if (s is MomUi.Failed) Text(s.error, style = IosType.footnote, color = c.red)
                    }
                }
            }
        }
        if (m.mom.isNotBlank()) {
            item {
                IosSection(header = "Minutes of Meeting") {
                    IosField(m.mom, { v -> vm.update { it.copy(mom = v) } }, "", singleLine = false, minLines = 6, divider = false)
                }
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosFilledButton("Kirim ke WhatsApp", { vm.persist(); shareToWhatsApp(context, m.mom) }, color = c.green, icon = Icons.AutoMirrored.Rounded.Send)
                    IosTintedButton("Salin MoM", { copyText(context, "MoM", m.mom) }, icon = Icons.Rounded.ContentCopy, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (actionItems.isNotEmpty()) {
            item { ActionItems(actionItems, onAdd = { vm.addActionItemsAsTasks(it) }) }
        }
        item {
            IosSection {
                IosRow("Hapus Meeting", titleColor = c.red, divider = false, onClick = { vm.stopRecording(); vm.delete(); onBack() })
            }
        }
    }
}

@Composable
private fun Recorder(
    listening: Boolean, startedAt: Long?, partial: String, error: String?, onToggle: () -> Unit,
    busy: Boolean = false, onRetry: (() -> Unit)? = null,
) {
    val c = Ios.colors
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(listening) {
        while (listening) { now = System.currentTimeMillis(); delay(500) }
    }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val dotAlpha by pulse.animateFloat(1f, 0.3f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "a")

    Column(
        Modifier.padding(horizontal = 16.dp).padding(top = 8.dp).fillMaxWidth()
            .clip(RoundedCornerShape(10.dp)).background(c.cell).padding(vertical = 20.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val secs = if (listening && startedAt != null) ((now - startedAt) / 1000).coerceAtLeast(0) else 0
        Text(
            "%02d:%02d".format(secs / 60, secs % 60),
            style = IosType.largeTitle.copy(fontFeatureSettings = "tnum"),
            color = if (listening) c.label else c.tertiaryLabel,
        )
        // Tombol rekam ala Voice Memos: lingkaran merah dalam cincin, jadi kotak saat merekam.
        Box(
            Modifier.size(72.dp).border(4.dp, c.tertiaryLabel, CircleShape).padding(7.dp)
                .clip(CircleShape).clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            if (listening) Box(Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)).background(c.red))
            else Box(Modifier.size(58.dp).clip(CircleShape).background(c.red))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (listening) Box(Modifier.size(8.dp).alpha(dotAlpha).clip(CircleShape).background(c.red))
            Text(
                when {
                    busy -> "Mentranskrip rekaman…"
                    error != null -> "  $error"
                    listening -> "  Mendengarkan…"
                    else -> "Tekan untuk mulai merekam"
                },
                style = IosType.footnote, color = if (error != null) c.orange else c.secondaryLabel,
            )
        }
        if (listening && partial.isNotBlank()) {
            Text(partial, style = IosType.callout, color = c.secondaryLabel, textAlign = TextAlign.Center)
        }
        if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = c.blue, strokeWidth = 2.dp)
        if (onRetry != null) IosTintedButton("Coba Lagi Transkripsi", onRetry)
    }
}

@Composable
private fun ActionItems(items: List<ActionItem>, onAdd: (List<ActionItem>) -> Unit) {
    val selected = remember(items) { mutableStateListOf<ActionItem>().apply { addAll(items) } }
    IosSection(header = "Action item", footer = "Pilih yang ingin dijadikan task di klien dan proyek meeting ini.") {
        items.forEachIndexed { i, a ->
            val meta = listOfNotNull(
                a.pic.takeIf { it.isNotBlank() }?.let { "PIC: $it" },
                a.dueEpochDay?.let { "Target: ${formatDate(it)}" },
            ).joinToString(" · ")
            IosRow(
                a.task, subtitle = meta.ifBlank { null },
                leading = { IosCheckCircle(a in selected, { if (a in selected) selected.remove(a) else selected.add(a) }) },
                divider = i < items.lastIndex,
                onClick = { if (a in selected) selected.remove(a) else selected.add(a) },
            )
        }
    }
    IosTintedButton(
        "Tambahkan ${selected.size} ke Task", { onAdd(selected.toList()) },
        enabled = selected.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().padding(16.dp),
    )
}
