package id.laporin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosField
import id.laporin.ui.ios.IosFilledButton
import id.laporin.ui.ios.IosIconButton
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosTintedButton

@Composable
fun ReportTab(reportText: String) {
    val context = LocalContext.current
    var text by remember(reportText) { mutableStateOf(reportText) }

    IosPage(
        title = "Laporan",
        trailing = { IosIconButton(Icons.Rounded.Refresh, "Susun ulang", { text = reportText }) },
    ) {
        item {
            IosSection(
                header = "Minggu ini",
                footer = "Done berisi task yang selesai 7 hari terakhir. On Progress berisi semua task yang belum selesai. Teks bisa diedit sebelum dikirim.",
            ) {
                IosField(text, { text = it }, "Belum ada task untuk dilaporkan.", singleLine = false, minLines = 8, divider = false)
            }
        }
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosFilledButton(
                    "Kirim ke WhatsApp", { shareToWhatsApp(context, text) },
                    enabled = text.isNotBlank(), color = Ios.colors.green, icon = Icons.AutoMirrored.Rounded.Send,
                )
                IosTintedButton("Salin teks", { copyText(context, "Laporan", text) }, enabled = text.isNotBlank(), icon = Icons.Rounded.ContentCopy)
            }
        }
    }
}
