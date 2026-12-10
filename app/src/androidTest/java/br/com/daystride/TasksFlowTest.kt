package br.com.daystride

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class TasksFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val tasksFile: File
        get() = InstrumentationRegistry.getInstrumentation().targetContext.filesDir.resolve("tasks.json")
    private var originalContents: ByteArray? = null

    @Before
    fun startWithEmptyStorage() {
        if (tasksFile.exists()) {
            originalContents = tasksFile.readBytes()
            assertTrue(tasksFile.delete())
        }
    }

    @After
    fun restoreStorage() {
        if (tasksFile.exists()) assertTrue(tasksFile.delete())
        originalContents?.let { tasksFile.writeBytes(it) }
    }

    @Test
    fun createEditCompleteAndDeleteWithPersistence() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitForText("Nenhuma tarefa ainda")
            compose.onNodeWithText("Nova tarefa").performClick()
            clickInForm("Salvar tarefa")
            waitForText("Informe o título da tarefa.")
            compose.onNodeWithTag("task-title").performTextReplacement("Revisar exercícios")

            scenario.recreate()
            compose.onNode(hasText("Revisar exercícios")).assertExists()
            clickInForm("Salvar tarefa")
            waitForText("Revisar exercícios")
            compose.onNodeWithText("Revisar exercícios").performClick()
            waitForText("Sem notas")
            compose.onNodeWithText("Não informado").assertIsDisplayed()
            compose.onNodeWithText("Normal").assertIsDisplayed()

            clickInForm("Editar tarefa")
            compose.onNodeWithTag("task-title").performTextReplacement("Revisar Kotlin")
            compose.onNodeWithTag("task-notes").performTextReplacement("Reler anotações")
            compose.onNodeWithTag("task-minutes").performTextReplacement("30")
            compose.onNodeWithTag("task-priority").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("Alta").performClick()
            clickInForm("Salvar tarefa")
            waitForText("30 min")
            compose.onNodeWithText("Alta").assertIsDisplayed()
            clickInForm("Concluir tarefa")
            waitForText("Reabrir tarefa")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Revisar Kotlin")
            compose.onNodeWithText("Prioridade: Alta").assertIsDisplayed()
            compose.onNodeWithText("Concluídas").performClick()
            compose.onNodeWithText("Revisar Kotlin").performClick()
            waitForText("Reabrir tarefa")
            compose.onNodeWithText("Reler anotações").assertIsDisplayed()
            compose.onNodeWithText("30 min").assertIsDisplayed()
            compose.onNodeWithText("Alta").assertIsDisplayed()
            clickInForm("Reabrir tarefa")
            waitForText("Concluir tarefa")
            clickInForm("Excluir tarefa")
            compose.onNodeWithText("Excluir", substring = false).performClick()
            waitForText("Nenhuma tarefa concluída")
            compose.onNodeWithText("Todas").performClick()
            waitForText("Nenhuma tarefa ainda")
        }
    }

    @Test
    fun loadAndSaveFailuresOfferAUsableRetry() {
        tasksFile.writeText("JSON inválido")
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForText("Falha ao carregar as tarefas")
            assertTrue(tasksFile.delete())
            compose.onNodeWithText("Tentar novamente").performClick()
            waitForText("Nenhuma tarefa ainda")

            assertTrue(tasksFile.mkdir())
            compose.onNodeWithText("Nova tarefa").performClick()
            compose.onNodeWithTag("task-title").performTextReplacement("Rascunho preservado")
            clickInForm("Salvar tarefa")
            waitForText("Falha ao salvar. Tente novamente.")
            compose.onNode(hasText("Rascunho preservado")).assertExists()
            assertTrue(tasksFile.delete())
            clickInForm("Salvar tarefa")
            waitForText("Tarefa criada.")
            waitForText("Rascunho preservado")
        }
    }

    private fun waitForText(text: String) {
        try {
            compose.waitUntil(timeoutMillis = 8_000) {
                compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (timeout: androidx.compose.ui.test.ComposeTimeoutException) {
            throw AssertionError("Text did not appear: $text", timeout)
        }
    }

    private fun clickInForm(text: String) {
        compose.onNodeWithText(text).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    }
}
