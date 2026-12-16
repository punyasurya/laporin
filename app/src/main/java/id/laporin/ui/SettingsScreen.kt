package id.laporin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import id.laporin.ai.Settings
import id.laporin.sync.CloudSync
import id.laporin.sync.GoogleSignIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(settings: Settings, sync: CloudSync, onBack: () -> Unit) {
    val user by sync.user.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var signInError by remember { mutableStateOf<String?>(null) }
    var key by remember { mutableStateOf(settings.apiKey) }
    var model by remember { mutableStateOf(settings.model) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Sinkron antar HP", style = MaterialTheme.typography.titleSmall)
            val u = user
            if (u == null) {
                Text("Masuk dengan akun Google supaya task tersimpan di cloud dan sama di semua HP.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    signInError = null
                    scope.launch {
                        try { GoogleSignIn.signIn(context) } catch (e: Exception) { signInError = e.message ?: e.toString() }
                    }
                }) { Text("Masuk dengan Google") }
                signInError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            } else {
                Text("Tersinkron sebagai ${u.email ?: u.uid}", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = { sync.signOut() }) { Text("Keluar") }
            }
            HorizontalDivider()

            Text("Kunci API Enrai", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = key, onValueChange = { key = it },
                label = { Text("sk-enrai-…") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Hanya tersimpan di HP ini.", style = MaterialTheme.typography.bodySmall)

            Text("Model AI untuk memahami perintah", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Settings.MODELS.forEach { m -> FilterChip(model == m, { model = m }, label = { Text(m) }) }
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = { settings.apiKey = key; settings.model = model; onBack() },
            ) { Text("Simpan") }
        }
    }
}
