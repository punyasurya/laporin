package id.laporin.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.laporin.report.Bullet
import id.laporin.report.LabelStyle
import id.laporin.report.ReportStyle
import id.laporin.report.SectionLabels
import id.laporin.report.Separator
import id.laporin.report.clientKey
import id.laporin.share.AchievementImage
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosAlert
import id.laporin.ui.ios.IosField
import id.laporin.ui.ios.IosFilledButton
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosSegmented
import id.laporin.ui.ios.IosSwitchRow
import id.laporin.ui.ios.IosTextButton
import id.laporin.ui.ios.IosTintedButton
import id.laporin.ui.ios.IosType

@Composable
fun ReportTab(vm: TaskViewModel, onHistory: () -> Unit) {
    val context = LocalContext.current
    val c = Ios.colors
    val tasks by vm.tasks.collectAsState()
    val style by vm.reportStyle.collectAsState()
    val generated = remember(tasks, style) { vm.buildReport(style) }
    var manual by remember(generated) { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var achievement by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val text = manual ?: generated
    val set: (ReportStyle) -> Unit = { vm.updateStyle(it) }
    val clients = tasks.map { it.clientKey() }.distinct().sortedBy { it.lowercase() }
    val dark = isSystemInDarkTheme()

    achievement?.let { bmp ->
        IosAlert(
            title = "Pencapaian Minggu Ini",
            onDismiss = { achievement = null },
            confirm = { IosTextButton("Bagikan", { AchievementImage.share(context, bmp); achievement = null }, bold = true) },
            dismiss = { IosTextButton("Tutup", { achievement = null }) },
        ) {
            Image(
                bmp.asImageBitmap(), "Pratinjau pencapaian",
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.FillWidth,
            )
        }
    }

    IosPage(title = "Laporan") {
        // Pratinjau ala gelembung chat WhatsApp
        item {
            IosSection(header = "Pratinjau", footer = "Done = selesai 7 hari terakhir. On Progress = semua yang belum selesai.") {
                Box(
                    Modifier.fillMaxWidth().background(if (dark) Color(0xFF0B141A) else Color(0xFFEFEAE2)).padding(12.dp),
                ) {
                    Box(
                        Modifier.widthIn(max = 520.dp).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 4.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                            .background(if (dark) Color(0xFF005C4B) else Color(0xFFD9FDD3)).padding(12.dp),
                    ) {
                        Text(
                            if (text.isBlank()) androidx.compose.ui.text.AnnotatedString("Belum ada task untuk dilaporkan.") else whatsappAnnotated(text),
                            style = IosType.callout, color = if (dark) Color(0xFFE9EDEF) else Color(0xFF111B21),
                        )
                    }
                }
                IosRow(
                    if (editing) "Selesai mengedit" else "Edit teks manual",
                    titleColor = c.blue, divider = editing, onClick = { editing = !editing },
                )
                if (editing) {
                    IosField(text, { manual = it }, "", singleLine = false, minLines = 6, divider = manual != null)
                    if (manual != null) IosRow("Kembalikan teks otomatis", titleColor = c.red, divider = false, onClick = { manual = null })
                }
            }
        }
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosFilledButton(
                    "Kirim ke WhatsApp", { vm.recordReport(text); shareToWhatsApp(context, text) },
                    enabled = text.isNotBlank(), color = c.green, icon = Icons.AutoMirrored.Rounded.Send,
                )
                IosTintedButton("Salin teks", { vm.recordReport(text); copyText(context, "Laporan", text) }, enabled = text.isNotBlank(), icon = Icons.Rounded.ContentCopy, modifier = Modifier.fillMaxWidth())
                IosTintedButton(
                    "Bagikan gambar pencapaian",
                    { achievement = AchievementImage.render(AchievementImage.stats(tasks, style)) },
                    icon = Icons.Rounded.EmojiEvents, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            val history by vm.reportHistory.collectAsState()
            IosSection {
                IosRow("Riwayat laporan", value = history.size.toString(), chevron = true, divider = false, onClick = onHistory)
            }
        }
        if (clients.isNotEmpty()) {
            item {
                IosSection(header = "Klien di laporan", footer = "Klien yang dimatikan tidak muncul di laporan maupun gambar pencapaian.") {
                    clients.forEachIndexed { i, name ->
                        IosSwitchRow(
                            name, name !in style.excludedClients,
                            { on -> set(style.copy(excludedClients = if (on) style.excludedClients - name else style.excludedClients + name)) },
                            divider = i < clients.lastIndex,
                        )
                    }
                }
            }
        }
        item {
            IosSection(header = "Judul") {
                IosSwitchRow("Tampilkan judul", style.showTitle, { set(style.copy(showTitle = it)) }, divider = style.showTitle)
                if (style.showTitle) {
                    IosField(style.titleText, { set(style.copy(titleText = it)) }, "Laporan Mingguan")
                    IosSwitchRow("Sertakan periode tanggal", style.titlePeriod, { set(style.copy(titlePeriod = it)) }, divider = false)
                }
            }
        }
        item {
            IosSection(header = "Desain laporan", footer = "Format memakai gaya WhatsApp: *tebal*, _miring_.") {
                IosSwitchRow("Kelompokkan per klien", style.groupByClient, { set(style.copy(groupByClient = it)) })
                IosSwitchRow("Nama proyek tebal", style.boldProject, { set(style.copy(boldProject = it)) })
                Picker("Label bagian", SectionLabels.entries.map { it.label }, style.labels.ordinal) {
                    set(style.copy(labels = SectionLabels.entries[it]))
                }
                Picker("Gaya label", listOf("Biasa", "Tebal", "Miring"), style.sectionStyle.ordinal) {
                    set(style.copy(sectionStyle = LabelStyle.entries[it]))
                }
                IosSwitchRow("Emoji di label (✅ ⏳)", style.sectionEmoji, { set(style.copy(sectionEmoji = it)) })
                Picker("Penanda daftar", Bullet.entries.map { it.label }, style.bullet.ordinal) {
                    set(style.copy(bullet = Bullet.entries[it]))
                }
                Picker("Pemisah antar proyek", Separator.entries.map { it.label }, style.separator.ordinal) {
                    set(style.copy(separator = Separator.entries[it]))
                }
                IosSwitchRow("Tampilkan target tanggal", style.showDue, { set(style.copy(showDue = it)) })
                IosSwitchRow("Tampilkan bagian kosong (-)", style.showEmptySection, { set(style.copy(showEmptySection = it)) })
                IosRow("Kembalikan format awal", titleColor = c.red, divider = false, onClick = {
                    set(ReportStyle(excludedClients = style.excludedClients))
                })
            }
        }
    }
}

@Composable
private fun Picker(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp)) {
        Text(title, style = IosType.body, color = Ios.colors.label)
        IosSegmented(options, selected, onSelect, Modifier.padding(top = 8.dp))
    }
    id.laporin.ui.ios.IosDivider()
}
