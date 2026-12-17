package id.laporin

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.navArgument
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import id.laporin.ui.CalendarTab
import id.laporin.ui.MeetingScreen
import id.laporin.ui.OnboardingScreen
import id.laporin.ui.ReportHistoryScreen
import id.laporin.ui.SearchScreen
import id.laporin.ui.ios.IosUndoToast
import id.laporin.reminder.Reminders
import id.laporin.widget.ACTION_VOICE
import id.laporin.widget.EXTRA_ACTION
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import id.laporin.ui.MeetingViewModel
import id.laporin.ui.MeetingsTab
import id.laporin.ui.ReportTab
import id.laporin.ui.SettingsTab
import id.laporin.ui.TaskEditScreen
import id.laporin.ui.TaskViewModel
import id.laporin.ui.TasksTab
import id.laporin.ui.VoiceDialog
import id.laporin.ui.VoiceUi
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosAlert
import id.laporin.ui.ios.IosField
import id.laporin.ui.ios.IosTabBar
import id.laporin.ui.ios.IosTextButton
import id.laporin.ui.ios.IosTheme
import id.laporin.ui.ios.TabItem

class MainActivity : ComponentActivity() {
    private val pendingAction = mutableStateOf<String?>(null)
    private val pendingTab = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readIntent(intent)
        setContent {
            IosTheme {
                LaporinNav(
                    pendingAction = pendingAction.value, pendingTab = pendingTab.value,
                    consumed = { pendingAction.value = null; pendingTab.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(i: Intent?) {
        pendingAction.value = i?.getStringExtra(EXTRA_ACTION)
        pendingTab.value = i?.getIntExtra(Reminders.EXTRA_TAB, -1)?.takeIf { it >= 0 }
    }
}

private val TABS = listOf(
    TabItem("Task", Icons.Rounded.CheckCircle),
    TabItem("Kalender", Icons.Rounded.CalendarMonth),
    TabItem("Meeting", Icons.Rounded.Groups),
    TabItem("Laporan", Icons.Rounded.Description),
    TabItem("Pengaturan", Icons.Rounded.Settings),
)

@Composable
private fun LaporinNav(pendingAction: String?, pendingTab: Int?, consumed: () -> Unit) {
    val nav = rememberNavController()
    val vm: TaskViewModel = viewModel()
    val meetingVm: MeetingViewModel = viewModel()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val meetings by meetingVm.meetings.collectAsStateWithLifecycle()
    val voice by vm.voice.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val app = context.applicationContext as LaporinApp
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var typing by remember { mutableStateOf(false) }
    var showOnboarding by remember { mutableStateOf(!vm.settings.onboarded) }
    val lastDeleted by vm.lastDeleted.collectAsStateWithLifecycle()
    val reportStyle by vm.reportStyle.collectAsStateWithLifecycle()
    val lastDeletedMeeting by meetingVm.lastDeleted.collectAsStateWithLifecycle()

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val all = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).orEmpty().filter { it.isNotBlank() }
            if (all.isNotEmpty()) vm.processCommand(all.first(), all.drop(1))
        }
    }
    val needKey = {
        Toast.makeText(context, "Isi kunci API Enrai dulu di Pengaturan", Toast.LENGTH_LONG).show()
        tab = 4
    }
    val startListening = {
        if (vm.settings.apiKey.isBlank()) needKey()
        else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Ucapkan perintah, mis. tambahin task di IAI…")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                if (Build.VERSION.SDK_INT >= 33) {
                    putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS, ArrayList(vm.biasingWords()))
                }
            }
            try {
                speech.launch(intent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "Pengenal suara tidak tersedia, silakan ketik perintah", Toast.LENGTH_LONG).show()
                typing = true
            }
        }
    }

    LaunchedEffect(pendingAction, pendingTab) {
        if (pendingTab != null) { nav.popBackStack("tabs", inclusive = false); tab = pendingTab }
        if (pendingAction == ACTION_VOICE) { nav.popBackStack("tabs", inclusive = false); tab = 0; startListening() }
        if (pendingAction != null || pendingTab != null) consumed()
    }

    if (showOnboarding) {
        OnboardingScreen(vm.settings, app.sync) { showOnboarding = false }
        return
    }

    Box(Modifier.fillMaxSize()) {
    NavHost(nav, startDestination = "tabs", modifier = Modifier.fillMaxSize().background(Ios.colors.background)) {
        composable("tabs") {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        0 -> TasksTab(
                            tasks = tasks,
                            onAdd = { c, p ->
                                nav.navigate("edit/new?client=${Uri.encode(c ?: "")}&project=${Uri.encode(p ?: "")}")
                            },
                            onOpen = { nav.navigate("edit/${it.id}") },
                            onToggle = { vm.toggleDone(it) },
                            onDelete = { vm.deleteMany(it) },
                            onPin = { vm.togglePin(it) },
                            onSearch = { nav.navigate("search") },
                            onMic = startListening,
                            onTypeCommand = { typing = true },
                            reportStyle = reportStyle,
                            onStyle = { vm.updateStyle(it) },
                        )
                        1 -> CalendarTab(
                            tasks = tasks,
                            onOpen = { nav.navigate("edit/${it.id}") },
                            onToggle = { vm.toggleDone(it) },
                            onAddOn = { day -> nav.navigate("edit/new?due=$day") },
                        )
                        2 -> MeetingsTab(
                            meetings = meetings,
                            onDelete = { meetingVm.deleteMeeting(it) },
                            onNew = { nav.navigate("meeting/new") },
                            onOpen = { nav.navigate("meeting/${it.id}") },
                        )
                        3 -> ReportTab(vm, onHistory = { nav.navigate("reports") })
                        else -> SettingsTab(settings = vm.settings, sync = app.sync, vm = vm)
                    }
                }
                IosTabBar(TABS, tab) { tab = it }
            }
        }
        composable(
            "edit/{id}?client={client}&project={project}&due={due}",
            arguments = listOf(
                navArgument("due") { type = NavType.LongType; defaultValue = -1L },
                navArgument("client") { type = NavType.StringType; defaultValue = "" },
                navArgument("project") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val id = entry.arguments?.getString("id")
            val original = tasks.firstOrNull { it.id == id }
            TaskEditScreen(
                original = original,
                prefillClient = entry.arguments?.getString("client").orEmpty(),
                prefillProject = entry.arguments?.getString("project").orEmpty(),
                prefillDue = entry.arguments?.getLong("due")?.takeIf { it >= 0 },
                clientSuggestions = vm.clients(),
                projectSuggestions = { vm.projects(it) },
                onSave = { vm.save(it); nav.popBackStack() },
                onDelete = { vm.delete(it); nav.popBackStack() },
                onBack = { nav.popBackStack() },
                hiddenFromReport = { it in reportStyle.excludedTasks },
                parentHidden = { c, p -> reportStyle.isHidden(c, p) },
                onHiddenChange = { id, hide ->
                    val s = vm.reportStyle.value
                    if (hide != (id in s.excludedTasks)) {
                        vm.updateStyle(s.copy(excludedTasks = if (hide) s.excludedTasks + id else s.excludedTasks - id))
                    }
                },
            )
        }
        composable("search") {
            SearchScreen(
                tasks = tasks, meetings = meetings,
                onOpenTask = { nav.navigate("edit/${it.id}") },
                onToggle = { vm.toggleDone(it) },
                onOpenMeeting = { nav.navigate("meeting/${it.id}") },
                onBack = { nav.popBackStack() },
            )
        }
        composable("reports") {
            val history by vm.reportHistory.collectAsStateWithLifecycle()
            ReportHistoryScreen(history, onDelete = { vm.deleteReport(it) }, onBack = { nav.popBackStack() })
        }
        composable("meeting/{id}") { entry ->
            val id = entry.arguments?.getString("id")
            LaunchedEffect(id) { meetingVm.open(id?.takeIf { it != "new" }) }
            MeetingScreen(meetingVm, onBack = { nav.popBackStack() })
        }
    }

    IosUndoToast(
        message = lastDeleted?.let { if (it.size == 1) "Task dihapus" else "${it.size} task dihapus" }
            ?: lastDeletedMeeting?.let { "Meeting dihapus" },
        action = "Urungkan",
        onAction = { if (lastDeleted != null) vm.undoDelete() else meetingVm.undoDelete() },
        onTimeout = { vm.clearUndo(); meetingVm.clearUndo() },
        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 64.dp),
    )
    }

    VoiceDialog(
        state = voice,
        onApply = { vm.applyActions(it) },
        onRetry = { (voice as? VoiceUi.Failed)?.let { vm.processCommand(it.heard) } },
        onDismiss = { vm.dismissVoice() },
    )

    if (typing) {
        var text by remember { mutableStateOf("") }
        IosAlert(
            title = "Ketik Perintah",
            onDismiss = { typing = false },
            confirm = {
                IosTextButton("Proses", {
                    typing = false
                    if (vm.settings.apiKey.isBlank()) needKey() else vm.processCommand(text)
                }, enabled = text.isNotBlank(), bold = true)
            },
            dismiss = { IosTextButton("Batal", { typing = false }) },
        ) {
            Box(Modifier.fillMaxWidth()) {
                IosField(text, { text = it }, "mis. task IAI Lounge redesign login sudah selesai", singleLine = false, minLines = 3, divider = false)
            }
        }
    }
}
