package br.com.daystride

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TaskFormTest {
    @Test
    fun blankOptionalFieldsBecomeNull() {
        val form = TaskForm(title = "  Revisar matéria  ", notes = "  ", minutes = "")
        assertFalse(form.validate().hasErrors)
        val task = form.toTask(id = "task-1", completed = false)
        assertEquals("Revisar matéria", task.title)
        assertNull(task.notes)
        assertNull(task.minutes)
        assertEquals(Priority.Normal, task.priority)
    }

    @Test
    fun durationMustBeAnIntegerInRange() {
        for (invalid in listOf("0", "-2", "1441", "4.5", "999999999999")) {
            assertNotNull(TaskForm(title = "Revisar", minutes = invalid).validate().minutes)
        }
        for (valid in listOf("1", "1440", " 30 ")) {
            assertNull(TaskForm(title = "Revisar", minutes = valid).validate().minutes)
        }
    }

    @Test
    fun titleIsRequiredAndTextLimitsAreChecked() {
        assertNotNull(TaskForm(title = " ").validate().title)
        assertNotNull(TaskForm(title = "a".repeat(81)).validate().title)
        assertNotNull(TaskForm(title = "Revisar", notes = "a".repeat(501)).validate().notes)
    }

    @Test
    fun taskFromPreviousVersionGetsNormalPriority() {
        val olderTask = """{"id":"task-1","title":"Revisar","notes":"Material","completed":true}"""
        val task = Json.decodeFromString<Task>(olderTask)
        assertEquals(Priority.Normal, task.priority)
        assertEquals("Material", task.notes)
        assertEquals(true, task.completed)
    }
}
