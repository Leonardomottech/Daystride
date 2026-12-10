@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package br.com.daystride

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class Filter(val label: String, val emptyLabel: String) {
    All("Todas", "Nenhuma tarefa ainda"),
    Pending("Pendentes", "Nenhuma tarefa pendente"),
    Completed("Concluídas", "Nenhuma tarefa concluída"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskListScreen(
    state: TaskListState,
    writing: Boolean,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(Filter.All) }
    Scaffold(topBar = { ScreenBar(stringResource(R.string.app_name)) }) { padding ->
        when (state) {
            TaskListState.Loading -> LoadingMessage(Modifier.padding(padding))
            TaskListState.Error -> StatusMessage(
                title = "Falha ao carregar as tarefas",
                description = "Tente ler novamente os dados salvos no aparelho.",
                modifier = Modifier.padding(padding),
                action = { Button(onClick = onRetry) { Text("Tentar novamente") } },
            )
            is TaskListState.Ready -> {
                val tasks = state.tasks
                val completedCount = tasks.count { it.completed }
                val shown = when (filter) {
                    Filter.All -> tasks
                    Filter.Pending -> tasks.filterNot { it.completed }
                    Filter.Completed -> tasks.filter { it.completed }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        SummaryCard(tasks.size, completedCount)
                    }
                    item {
                        Button(
                            onClick = {
                                filter = Filter.All
                                onAdd()
                            },
                            enabled = !writing,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                        ) { Text("Nova tarefa") }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Filter.entries.forEach { option ->
                                FilterChip(
                                    selected = filter == option,
                                    onClick = { filter = option },
                                    label = { Text(option.label) },
                                )
                            }
                        }
                    }
                    if (shown.isEmpty()) {
                        item {
                            StatusMessage(
                                title = filter.emptyLabel,
                                description = if (tasks.isEmpty()) "Toque em Nova tarefa para começar." else null,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    items(shown, key = { it.id }) { task ->
                        TaskCard(task, enabled = !writing, onClick = { onOpen(task.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(total: Int, completed: Int) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Meu progresso", style = MaterialTheme.typography.titleMedium)
            Text(
                "${total - completed} em aberto",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            LinearProgressIndicator(
                progress = { if (total == 0) 0f else completed.toFloat() / total },
                modifier = Modifier.fillMaxWidth(),
                color = colors.onPrimaryContainer,
                trackColor = colors.onPrimaryContainer.copy(alpha = 0.18f),
            )
            Text("$completed de $total concluídas", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun TaskCard(task: Task, enabled: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                task.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            task.notes?.let {
                Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                listOfNotNull(task.status, task.minutes?.let { "$it min" }).joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                "Prioridade: ${task.priority.label}",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
fun TaskDetailsScreen(
    task: Task,
    writing: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Scaffold(topBar = { ScreenBar("Detalhes", onBack, backEnabled = !writing) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(task.status, style = MaterialTheme.typography.labelLarge)
                    Text(
                        task.title,
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            DetailField("Notas", task.notes ?: "Sem notas")
            DetailField("Prioridade", task.priority.label)
            DetailField("Tempo estimado", task.minutes?.let { "$it min" } ?: "Não informado")
            Button(onClick = onToggle, enabled = !writing, modifier = Modifier.fillMaxWidth()) {
                Text(if (task.completed) "Reabrir tarefa" else "Concluir tarefa")
            }
            OutlinedButton(onClick = onEdit, enabled = !writing, modifier = Modifier.fillMaxWidth()) {
                Text("Editar tarefa")
            }
            TextButton(
                onClick = { confirmDelete = true },
                enabled = !writing,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text("Excluir tarefa", color = MaterialTheme.colorScheme.error) }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir esta tarefa?") },
            text = { Text("A tarefa será removida do aparelho.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun DetailField(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun TaskEditorScreen(
    task: Task?,
    writing: Boolean,
    onBack: () -> Unit,
    onSave: (TaskForm) -> FormErrors,
) {
    var title by rememberSaveable { mutableStateOf(task?.title.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(task?.notes.orEmpty()) }
    var minutes by rememberSaveable { mutableStateOf(task?.minutes?.toString().orEmpty()) }
    var priority by rememberSaveable { mutableStateOf(task?.priority ?: Priority.Normal) }
    var priorityExpanded by remember { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val form = TaskForm(title, notes, minutes, priority)
    val errors = if (submitted) form.validate() else FormErrors()
    val focus = LocalFocusManager.current
    val fieldShape = RoundedCornerShape(12.dp)
    val fieldBackground = MaterialTheme.colorScheme.surfaceContainer
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = fieldBackground,
        unfocusedContainerColor = fieldBackground,
        disabledContainerColor = fieldBackground,
        errorContainerColor = fieldBackground,
    )
    val submit = {
        submitted = true
        if (!onSave(form).hasErrors) focus.clearFocus()
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = { ScreenBar(if (task == null) "Nova tarefa" else "Editar tarefa", onBack, !writing) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(81) },
                modifier = Modifier.fillMaxWidth().testTag("task-title"),
                enabled = !writing,
                label = { Text("Título") },
                isError = errors.title != null,
                shape = fieldShape,
                colors = fieldColors,
                supportingText = { Text(errors.title ?: "Obrigatório · até 80 caracteres") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(501) },
                modifier = Modifier.fillMaxWidth().testTag("task-notes"),
                enabled = !writing,
                label = { Text("Notas") },
                isError = errors.notes != null,
                shape = fieldShape,
                colors = fieldColors,
                supportingText = { Text(errors.notes ?: "Opcional · até 500 caracteres") },
                minLines = 3,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            OutlinedTextField(
                value = minutes,
                onValueChange = { minutes = it.take(12) },
                modifier = Modifier.fillMaxWidth().testTag("task-minutes"),
                enabled = !writing,
                label = { Text("Tempo estimado em minutos") },
                isError = errors.minutes != null,
                shape = fieldShape,
                colors = fieldColors,
                supportingText = { Text(errors.minutes ?: "Opcional · de 1 a 1440") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            ExposedDropdownMenuBox(
                expanded = priorityExpanded,
                onExpandedChange = { priorityExpanded = it },
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = priority.label,
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = !writing)
                        .testTag("task-priority"),
                    readOnly = true,
                    enabled = !writing,
                    singleLine = true,
                    label = { Text("Prioridade") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = priorityExpanded) },
                    shape = fieldShape,
                    colors = fieldColors,
                )
                ExposedDropdownMenu(
                    expanded = priorityExpanded,
                    onDismissRequest = { priorityExpanded = false },
                ) {
                    Priority.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                priority = option
                                priorityExpanded = false
                            },
                        )
                    }
                }
            }
            Button(
                onClick = submit,
                enabled = !writing,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (writing) "Salvando…" else "Salvar tarefa") }
        }
    }
}

@Composable
fun TaskDestination(
    state: TaskListState,
    id: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    content: @Composable (Task?) -> Unit,
) {
    if (state is TaskListState.Ready) {
        val task = state.tasks.firstOrNull { it.id == id }
        if (id == null || task != null) {
            content(task)
            return
        }
    }

    Scaffold(topBar = { ScreenBar(stringResource(R.string.app_name), onBack) }) { padding ->
        val modifier = Modifier.padding(padding)
        when (state) {
            TaskListState.Loading -> LoadingMessage(modifier)
            TaskListState.Error -> StatusMessage(
                title = "Falha ao carregar as tarefas",
                modifier = modifier.fillMaxWidth(),
                action = { Button(onClick = onRetry) { Text("Tentar novamente") } },
            )
            is TaskListState.Ready -> StatusMessage(
                title = "Tarefa indisponível",
                modifier = modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ScreenBar(title: String, onBack: (() -> Unit)? = null, backEnabled: Boolean = true) {
    TopAppBar(
        title = {
            Text(title, Modifier.semantics { heading() }, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
            if (onBack != null) {
                val color = if (backEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                IconButton(onClick = onBack, enabled = backEnabled, modifier = Modifier.semantics {
                    contentDescription = "Voltar"
                }) {
                    Canvas(Modifier.size(24.dp)) {
                        val left = Offset(size.width * 0.22f, size.height / 2)
                        val stroke = 2.dp.toPx()
                        drawLine(color, left, Offset(size.width * 0.78f, left.y), stroke, StrokeCap.Round)
                        drawLine(color, left, Offset(size.width / 2, size.height * 0.22f), stroke, StrokeCap.Round)
                        drawLine(color, left, Offset(size.width / 2, size.height * 0.78f), stroke, StrokeCap.Round)
                    }
                }
            }
        },
    )
}

@Composable
private fun LoadingMessage(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            Text("Carregando tarefas…")
        }
    }
}

@Composable
private fun StatusMessage(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            action?.invoke()
        }
    }
}

private val Task.status: String get() = if (completed) "Concluída" else "Pendente"
