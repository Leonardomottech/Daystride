package br.com.daystride

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Priority(val label: String) {
    @SerialName("low")
    Low("Baixa"),

    @SerialName("normal")
    Normal("Normal"),

    @SerialName("high")
    High("Alta"),
}

@Serializable
data class Task(
    val id: String,
    val title: String,
    val notes: String? = null,
    val minutes: Int? = null,
    val completed: Boolean = false,
    val priority: Priority = Priority.Normal,
)
