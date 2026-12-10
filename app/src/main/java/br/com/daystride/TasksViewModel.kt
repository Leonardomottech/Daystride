package br.com.daystride

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface TaskListState {
    data object Loading : TaskListState
    data object Error : TaskListState
    data class Ready(val tasks: List<Task>) : TaskListState
}

data class ActionFeedback(val text: String, val returnToPreviousScreen: Boolean = false)

data class TasksUiState(
    val list: TaskListState = TaskListState.Loading,
    val writing: Boolean = false,
    val feedback: ActionFeedback? = null,
)

class TasksViewModel(private val repository: TaskRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(TasksUiState())
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    fun retryLoad() {
        if (mutableState.value.list == TaskListState.Error) load()
    }

    private fun load() {
        mutableState.value = TasksUiState()
        viewModelScope.launch {
            val list = try {
                TaskListState.Ready(repository.load())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                TaskListState.Error
            }
            mutableState.update { it.copy(list = list) }
        }
    }

    fun saveTask(id: String?, form: TaskForm): FormErrors {
        val errors = form.validate()
        if (errors.hasErrors) return errors

        val tasks = availableTasks() ?: return errors
        val existing = tasks.firstOrNull { it.id == id }
        if (id != null && existing == null) return errors

        val task = form.toTask(id ?: UUID.randomUUID().toString(), existing?.completed ?: false)
        if (existing == null) {
            write(listOf(task) + tasks, ActionFeedback("Tarefa criada.", returnToPreviousScreen = true))
        } else {
            write(
                tasks.map { if (it.id == id) task else it },
                ActionFeedback("Alterações salvas.", returnToPreviousScreen = true),
            )
        }
        return errors
    }

    fun toggleTask(id: String) {
        val tasks = availableTasks() ?: return
        val task = tasks.firstOrNull { it.id == id } ?: return
        val updated = task.copy(completed = !task.completed)
        val message = if (updated.completed) "Tarefa concluída." else "Tarefa reaberta."
        write(tasks.map { if (it.id == id) updated else it }, ActionFeedback(message))
    }

    fun deleteTask(id: String) {
        val tasks = availableTasks() ?: return
        write(
            tasks.filterNot { it.id == id },
            ActionFeedback("Tarefa excluída.", returnToPreviousScreen = true),
        )
    }

    fun acknowledge(feedback: ActionFeedback) {
        mutableState.update {
            if (it.feedback === feedback) it.copy(feedback = null) else it
        }
    }

    private fun availableTasks(): List<Task>? {
        val current = mutableState.value
        if (current.writing) return null
        return (current.list as? TaskListState.Ready)?.tasks
    }

    private fun write(updated: List<Task>, success: ActionFeedback) {
        mutableState.update { it.copy(writing = true, feedback = null) }
        viewModelScope.launch {
            try {
                repository.save(updated)
                mutableState.update {
                    it.copy(list = TaskListState.Ready(updated), writing = false, feedback = success)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update {
                    it.copy(writing = false, feedback = ActionFeedback("Falha ao salvar. Tente novamente."))
                }
            }
        }
    }
}
