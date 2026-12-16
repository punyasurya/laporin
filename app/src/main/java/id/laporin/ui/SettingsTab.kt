package id.laporin.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import id.laporin.BuildConfig
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import id.laporin.ui.ios.IosAlert
import id.laporin.ui.ios.IosTextButton
import id.laporin.ai.Settings
import id.laporin.sync.CloudSync
import id.laporin.sync.GoogleSignIn
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosPage
import id.laporin.ui.ios.IosRow
import id.laporin.ui.ios.IosSection
import id.laporin.ui.ios.IosType
import kotlinx.coroutines.launch

@Composable
fun SettingsTab(settings: Settings, sync: CloudSync, vm: TaskViewModel) {
    val context = LocalContext.current
    val importPreview by vm.importPreview.collectAsState()
    val importMessage by vm.importMessage.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text != null) vm.readImport(text)
        }
    }
    val c = Ios.colors
    val user by sync.user.collectAsState()
    val scope = rememberCoroutineScope()
    var signInError by remember { mutableStateOf<String?>(null) }
    var key by remember { mutableStateOf(settings.apiKey) }
    var model by remember { mutableStateOf(settings.model) }
    var sttKey by remember { mutableStateOf(settings.sttKey) }
    var remindReport by remember { mutableStateOf(settings.reminderReport) }
    var remindDue by remember { mutableStateOf(settings.reminderDue) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val applyReminders = {
        if (android.os.Build.VERSION.SDK_INT >= 33) notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        id.laporin.reminder.Reminders.schedule(context)
    }

    importPreview?.let { items ->
        ImportDialog(items, onConfirm = { vm.confirmImport(it) }, onCancel = { vm.cancelImport() })
    }

    IosPage(title = "Pengaturan") {
        item {
            val u = user
            IosSection(
                header = "Akun dan sinkron",
                footer = signInError ?: if (u == null) "Masuk supaya task dan catatan meeting tersimpan di cloud dan sama di semua HP." else "Task dan meeting tersinkron otomatis, juga saat offline.",
            ) {
                if (u == null) {
                    IosRow("Masuk dengan Google", titleColor = c.blue, divider = false, onClick = {
                        signInError = null
                        scope.launch {
                            try { GoogleSignIn.signIn(context) } catch (e: Exception) { signInError = e.message ?: e.toString() }
                        }
                    })
                } else {
                    IosRow(u.displayName ?: "Akun Google", subtitle = u.email)
                    IosRow("Keluar", titleColor = c.red, divider = false, onClick = { sync.signOut() })
                }
            }
        }
        item {
            IosSection(header = "Kunci API Enrai", footer = "Hanya tersimpan di HP ini.") {
                BasicTextField(
                    value = key,
                    onValueChange = { key = it; settings.apiKey = it },
                    singleLine = true,
                    textStyle = IosType.body.copy(color = c.label),
                    cursorBrush = SolidColor(c.blue),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        androidx.compose.foundation.layout.Box {
                            if (key.isEmpty()) androidx.compose.material3.Text("sk-enrai-…", style = IosType.body, color = c.tertiaryLabel)
                            inner()
                        }
                    },
                )
            }
        }
        item {
            IosSection(header = "Pengingat", footer = "Notifikasi dikirim walau aplikasi tertutup.") {
                id.laporin.ui.ios.IosSwitchRow(
                    "Laporan mingguan", remindReport,
                    { remindReport = it; settings.reminderReport = it; applyReminders() },
                    subtitle = "Setiap Jumat pukul 16.00",
                )
                id.laporin.ui.ios.IosSwitchRow(
                    "Task mendekati target", remindDue,
                    { remindDue = it; settings.reminderDue = it; applyReminders() },
                    subtitle = "Setiap hari pukul 08.00", divider = false,
                )
            }
        }
        item {
            IosSection(
                header = "Transkripsi meeting akurat (opsional)",
                footer = "Isi kunci API Groq (gratis di console.groq.com) untuk memakai Whisper. Audio meeting direkam lalu ditranskrip setelah selesai, jauh lebih akurat daripada pengenal suara bawaan. Kosongkan untuk mode langsung.",
            ) {
                BasicTextField(
                    value = sttKey,
                    onValueChange = { sttKey = it; settings.sttKey = it },
                    singleLine = true,
                    textStyle = IosType.body.copy(color = c.label),
                    cursorBrush = SolidColor(c.blue),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        androidx.compose.foundation.layout.Box {
                            if (sttKey.isEmpty()) Text("gsk_…", style = IosType.body, color = c.tertiaryLabel)
                            inner()
                        }
                    },
                )
            }
        }
        item {
            IosSection(header = "Model AI", footer = "Dipakai untuk memahami perintah suara dan menyusun MoM.") {
                Settings.MODELS.forEachIndexed { i, m ->
                    IosRow(
                        m, divider = i < Settings.MODELS.lastIndex,
                        trailing = { if (m == model) Icon(Icons.Rounded.Check, null, tint = c.blue) },
                        onClick = { model = m; settings.model = m },
                    )
                }
            }
        }
        item {
            IosSection(
                header = "Impor",
                footer = importMessage ?: "Di ProjTree buka Rekap, tekan \u201CEkspor ke Laporin\u201D, lalu pilih file JSON-nya di sini. Impor ulang aman, tidak membuat task dobel.",
            ) {
                IosRow("Impor dari ProjTree", titleColor = c.blue, chevron = true, divider = false, onClick = {
                    vm.clearImportMessage()
                    picker.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                })
            }
        }
        item {
            IosSection(header = "Tentang") {
                IosRow("Versi", value = BuildConfig.VERSION_NAME, divider = false)
            }
        }
    }
}

@Composable
private fun ImportDialog(items: List<id.laporin.importer.ProjTreeItem>, onConfirm: (Boolean) -> Unit, onCancel: () -> Unit) {
    val open = items.count { !it.isDone }
    IosAlert(
        title = "Impor dari ProjTree",
        onDismiss = onCancel,
        confirm = {
            Column(horizontalAlignment = Alignment.End) {
                IosTextButton("Yang belum selesai ($open)", { onConfirm(true) }, bold = true)
                IosTextButton("Semua catatan (${items.size})", { onConfirm(false) })
                IosTextButton("Batal", onCancel)
            }
        },
    ) {
        Text(
            "Ditemukan ${items.size} catatan dari ${items.map { it.project }.distinct().size} proyek, $open di antaranya belum selesai.",
            style = IosType.body, color = Ios.colors.label,
        )
    }
}
