package id.laporin

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import id.laporin.ui.ReportScreen
import id.laporin.ui.SettingsScreen
import id.laporin.ui.TaskEditScreen
import id.laporin.ui.TaskListScreen
import id.laporin.ui.TaskViewModel
import id.laporin.ui.VoiceDialog
import id.laporin.ui.VoiceUi

private val Brand = Color(0xFF1E5EFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF8FB0FF))
            else lightColorScheme(primary = Brand)
            MaterialTheme(colorScheme = colors) { LaporinNav() }
        }
    }
}

@Composable
private fun LaporinNav() {
    val nav = rememberNavController()
    val vm: TaskViewModel = viewModel()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val voice by vm.voice.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var typing by remember { mutableStateOf(false) }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!text.isNullOrBlank()) vm.processCommand(text)
        }
    }
    val startListening = {
        if (vm.settings.apiKey.isBlank()) {
            Toast.makeText(context, "Isi kunci API Enrai dulu di Pengaturan", Toast.LENGTH_LONG).show()
            nav.navigate("settings")
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Ucapkan perintah, mis. tambahin task di IAI…")
            }
            try {
                speech.launch(intent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "Pengenal suara tidak tersedia, silakan ketik perintah", Toast.LENGTH_LONG).show()
                typing = true
            }
        }
    }

    NavHost(nav, startDestination = "list") {
        composable("list") {
            TaskListScreen(
                tasks = tasks,
                onAdd = { nav.navigate("edit/new") },
                onOpen = { nav.navigate("edit/${it.id}") },
                onToggle = { vm.toggleDone(it) },
                onReport = { nav.navigate("report") },
                onMic = startListening,
                onTypeCommand = { typing = true },
                onSettings = { nav.navigate("settings") },
            )
        }
        composable("edit/{id}") { entry ->
            val id = entry.arguments?.getString("id")
            val original = tasks.firstOrNull { it.id == id }
            TaskEditScreen(
                original = original,
                clientSuggestions = vm.clients(),
                projectSuggestions = { vm.projects(it) },
                onSave = { vm.save(it); nav.popBackStack() },
                onDelete = { vm.delete(it); nav.popBackStack() },
                onBack = { nav.popBackStack() },
            )
        }
        composable("report") {
            ReportScreen(initialText = vm.buildReport(), onBack = { nav.popBackStack() })
        }
        composable("settings") {
            SettingsScreen(settings = vm.settings, sync = (context.applicationContext as LaporinApp).sync, onBack = { nav.popBackStack() })
        }
    }

    VoiceDialog(
        state = voice,
        onApply = { vm.applyActions(it) },
        onRetry = { (voice as? VoiceUi.Failed)?.let { vm.processCommand(it.heard) } },
        onDismiss = { vm.dismissVoice() },
    )

    if (typing) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { typing = false },
            title = { Text("Ketik perintah") },
            text = {
                OutlinedTextField(
                    text, { text = it }, minLines = 3, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("mis. task IAI Lounge redesign login selesai") },
                )
            },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = {
                    typing = false
                    if (vm.settings.apiKey.isBlank()) nav.navigate("settings") else vm.processCommand(text)
                }) { Text("Proses") }
            },
            dismissButton = { TextButton(onClick = { typing = false }) { Text("Batal") } },
        )
    }
}
