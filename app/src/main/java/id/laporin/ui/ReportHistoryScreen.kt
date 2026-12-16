package id.laporin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.laporin.data.ReportLog
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosAlert
import id.laporin.ui.ios.IosBackButton
import id.laporin.ui.ios.IosFootnote
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosTextButton
import id.laporin.ui.ios.IosType
import id.laporin.ui.ios.SwipeToDelete
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val histFmt = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy · HH.mm", Locale("id", "ID"))

@Composable
fun ReportHistoryScreen(reports: List<ReportLog>, onDelete: (ReportLog) -> Unit, onBack: () -> Unit) {
    val c = Ios.colors
    val context = LocalContext.current
    var open by remember { mutableStateOf<ReportLog?>(null) }

    open?.let { r ->
        IosAlert(
            title = Instant.ofEpochMilli(r.sentAt).atZone(ZoneId.systemDefault()).format(histFmt),
            onDismiss = { open = null },
            confirm = {
                Column {
                    IosTextButton("Kirim ulang ke WhatsApp", { shareToWhatsApp(context, r.text); open = null }, bold = true)
                    IosTextButton("Salin", { copyText(context, "Laporan", r.text); open = null })
                    IosTextButton("Tutup", { open = null })
                }
            },
        ) {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(whatsappAnnotated(r.text), style = IosType.subhead, color = c.label)
            }
        }
    }

    IosPage(title = "Riwayat Laporan", leading = { IosBackButton("Laporan", onBack) }) {
        if (reports.isEmpty()) {
            item { IosFootnote("Belum ada laporan terkirim. Laporan tersimpan otomatis setiap kali Anda menekan Kirim atau Salin.", center = true) }
        } else {
            item {
                IosSection {
                    reports.forEachIndexed { i, r ->
                        key(r.id) {
                            SwipeToDelete(onDelete = { onDelete(r) }) {
                                IosRow(
                                    Instant.ofEpochMilli(r.sentAt).atZone(ZoneId.systemDefault()).format(histFmt).replaceFirstChar { it.uppercase() },
                                    modifier = Modifier.background(c.cell),
                                    subtitle = r.text.lineSequence().firstOrNull { it.isNotBlank() }?.replace("*", "")?.take(60),
                                    chevron = true, divider = i < reports.lastIndex,
                                    onClick = { open = r },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
