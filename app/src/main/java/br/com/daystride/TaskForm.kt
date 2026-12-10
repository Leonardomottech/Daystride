package br.com.daystride

data class TaskForm(
    val title: String = "",
    val notes: String = "",
    val minutes: String = "",
    val priority: Priority = Priority.Normal,
) {
    fun validate(): FormErrors {
        val enteredMinutes = minutes.trim()
        return FormErrors(
            title = when {
                title.isBlank() -> "Informe o título da tarefa."
                title.trim().length > 80 -> "Use até 80 caracteres no título."
                else -> null
            },
            notes = if (notes.trim().length > 500) "Use até 500 caracteres nas notas." else null,
            minutes = if (enteredMinutes.isNotEmpty() && enteredMinutes.toIntOrNull() !in 1..1440) {
                "Informe um número inteiro entre 1 e 1440."
            } else {
                null
            },
        )
    }

    fun toTask(id: String, completed: Boolean): Task = Task(
        id = id,
        title = title.trim(),
        notes = notes.trim().takeIf { it.isNotEmpty() },
        minutes = minutes.trim().toIntOrNull(),
        completed = completed,
        priority = priority,
    )
}

data class FormErrors(
    val title: String? = null,
    val notes: String? = null,
    val minutes: String? = null,
) {
    val hasErrors: Boolean get() = title != null || notes != null || minutes != null
}
