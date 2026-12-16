package id.laporin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import id.laporin.ui.ReportScreen
import id.laporin.ui.TaskEditScreen
import id.laporin.ui.TaskListScreen
import id.laporin.ui.TaskViewModel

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

@androidx.compose.runtime.Composable
private fun LaporinNav() {
    val nav = rememberNavController()
    val vm: TaskViewModel = viewModel()
    val tasks by vm.tasks.collectAsStateWithLifecycle()

    NavHost(nav, startDestination = "list") {
        composable("list") {
            TaskListScreen(
                tasks = tasks,
                onAdd = { nav.navigate("edit/new") },
                onOpen = { nav.navigate("edit/${it.id}") },
                onToggle = { vm.toggleDone(it) },
                onReport = { nav.navigate("report") },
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
    }
}
