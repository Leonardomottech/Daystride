package br.com.daystride

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

class MainActivity : ComponentActivity() {
    private val tasksViewModel by viewModels<TasksViewModel> {
        viewModelFactory {
            initializer { TasksViewModel(JsonTaskRepository(filesDir.resolve("tasks.json"))) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MaterialTheme(colorScheme = TaskColors) {
                TasksApp(tasksViewModel)
            }
        }
    }
}

@Serializable
private data object TaskList : NavKey

@Serializable
private data class TaskDetails(val id: String) : NavKey

@Serializable
private data class TaskEditor(val id: String? = null) : NavKey

@Composable
private fun TasksApp(viewModel: TasksViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(TaskList)
    val snackbar = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val goBack = {
        if (!state.writing && backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        Unit
    }

    LaunchedEffect(state.feedback) {
        val feedback = state.feedback ?: return@LaunchedEffect
        if (feedback.returnToPreviousScreen) goBack()
        snackbar.currentSnackbarData?.dismiss()
        snackbarScope.launch { snackbar.showSnackbar(feedback.text) }
        viewModel.acknowledge(feedback)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar, Modifier.navigationBarsPadding().imePadding()) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavDisplay(
                backStack = backStack,
                onBack = goBack,
                entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
                entryProvider = entryProvider {
                    entry<TaskList> {
                        TaskListScreen(
                            state = state.list,
                            writing = state.writing,
                            onRetry = viewModel::retryLoad,
                            onAdd = {
                                if (backStack.lastOrNull() == TaskList) backStack.add(TaskEditor())
                            },
                            onOpen = { id ->
                                if (backStack.lastOrNull() == TaskList) backStack.add(TaskDetails(id))
                            },
                        )
                    }
                    entry<TaskDetails> { key ->
                        TaskDestination(state.list, key.id, goBack, viewModel::retryLoad) { task ->
                            requireNotNull(task)
                            TaskDetailsScreen(
                                task = task,
                                writing = state.writing,
                                onBack = goBack,
                                onEdit = {
                                    if (backStack.lastOrNull() == key) backStack.add(TaskEditor(task.id))
                                },
                                onToggle = { viewModel.toggleTask(task.id) },
                                onDelete = { viewModel.deleteTask(task.id) },
                            )
                        }
                    }
                    entry<TaskEditor> { key ->
                        TaskDestination(state.list, key.id, goBack, viewModel::retryLoad) { task ->
                            TaskEditorScreen(
                                task = task,
                                writing = state.writing,
                                onBack = goBack,
                                onSave = { form -> viewModel.saveTask(key.id, form) },
                            )
                        }
                    }
                },
            )
            if (state.writing) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

private val TaskColors = darkColorScheme(
    primary = Color(0xFF98D4B2),
    onPrimary = Color(0xFF10251C),
    primaryContainer = Color(0xFF38493F),
    onPrimaryContainer = Color(0xFFC8EAD7),
    secondary = Color(0xFFAEC9BD),
    onSecondary = Color(0xFF23352E),
    secondaryContainer = Color(0xFF38493F),
    onSecondaryContainer = Color(0xFFC8EAD7),
    background = Color(0xFF13181E),
    surface = Color(0xFF13181E),
    surfaceContainerLow = Color(0xFF1F2730),
    surfaceContainer = Color(0xFF29333C),
    surfaceContainerHigh = Color(0xFF29333C),
    onSurface = Color(0xFFF2F5F7),
    onSurfaceVariant = Color(0xFFB2BDCA),
    outline = Color(0xFF7C8895),
    outlineVariant = Color(0xFF59616C),
)
