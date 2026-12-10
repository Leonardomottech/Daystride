package br.com.daystride

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

interface TaskRepository {
    suspend fun load(): List<Task>
    suspend fun save(tasks: List<Task>)
}

class JsonTaskRepository(private val file: File) : TaskRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): List<Task> = withContext(Dispatchers.IO) {
        val contents = try {
            Files.readAllBytes(file.toPath()).decodeToString(throwOnInvalidSequence = true)
        } catch (_: NoSuchFileException) {
            return@withContext emptyList()
        }
        json.decodeFromString<List<Task>>(contents)
    }

    override suspend fun save(tasks: List<Task>) = withContext(Dispatchers.IO) {
        val directory = requireNotNull(file.parentFile).toPath()
        val temporary = Files.createTempFile(directory, "tasks-", ".tmp").toFile()
        try {
            temporary.outputStream().use { output ->
                output.write(json.encodeToString(tasks).encodeToByteArray())
                output.fd.sync()
            }
            Files.move(temporary.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary.toPath())
        }
        Unit
    }
}
