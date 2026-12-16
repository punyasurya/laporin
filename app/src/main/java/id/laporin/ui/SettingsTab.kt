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
fun SettingsTab(settings: Settings, sync: CloudSync) {
    val c = Ios.colors
    val user by sync.user.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var signInError by remember { mutableStateOf<String?>(null) }
    var key by remember { mutableStateOf(settings.apiKey) }
    var model by remember { mutableStateOf(settings.model) }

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
            IosSection(header = "Tentang") {
                IosRow("Versi", value = BuildConfig.VERSION_NAME, divider = false)
            }
        }
    }
}

