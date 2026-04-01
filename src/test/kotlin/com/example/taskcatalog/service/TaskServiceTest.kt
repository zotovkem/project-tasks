package com.example.taskcatalog.service

import com.example.taskcatalog.dto.CreateTaskRequest
import com.example.taskcatalog.dto.UpdateStatusRequest
import com.example.taskcatalog.exception.TaskNotFoundException
import com.example.taskcatalog.model.Task
import com.example.taskcatalog.model.TaskStatus
import com.example.taskcatalog.repository.TaskRepositoryImpl
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import reactor.test.StepVerifier
import java.time.LocalDateTime

class TaskServiceTest {
    private val taskRepository = mockk<TaskRepositoryImpl>()
    private val service = TaskServiceImpl(taskRepository)

    private val sampleTask =
        Task(
            id = 1L,
            title = "Prepare report",
            description = "Monthly financial report",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.of(2026, 3, 26, 12, 0, 0),
            updatedAt = LocalDateTime.of(2026, 3, 26, 12, 0, 0),
        )

    @Test
    fun `createTask saves new task and returns dto`() {
        every { taskRepository.save(any()) } answers {
            val t = firstArg<Task>()
            t.copy(id = 42L)
        }

        StepVerifier.create(
                service.createTask(
                    CreateTaskRequest(
                        title = "Prepare report",
                        description = "Monthly financial report",
                    ),
                ),
            ).assertNext {
                assertEquals(42L, it.id)
                assertEquals("Prepare report", it.title)
                assertEquals("Monthly financial report", it.description)
                assertEquals(TaskStatus.NEW, it.status)
            }.verifyComplete()

        verify {
            taskRepository.save(
                match {
                    it.id == TaskRepositoryImpl.NEW_ID &&
                        it.title == "Prepare report" &&
                        it.description == "Monthly financial report" &&
                        it.status == TaskStatus.NEW
                },
            )
        }
    }

    @Test
    fun `getTaskById returns dto when found`() {
        every { taskRepository.findById(1L) } returns sampleTask

        StepVerifier.create(service.getTaskById(1L))
            .assertNext {
                assertEquals(1L, it.id)
                assertEquals(TaskStatus.NEW, it.status)
            }
            .verifyComplete()
    }

    @Test
    fun `getTaskById errors when missing`() {
        every { taskRepository.findById(99L) } returns null

        StepVerifier.create(service.getTaskById(99L))
            .expectError(TaskNotFoundException::class.java)
            .verify()
    }

    @Test
    fun `updateStatus updates and returns dto`() {
        val updated =
            sampleTask.copy(status = TaskStatus.DONE, updatedAt = LocalDateTime.of(2026, 3, 27, 10, 0, 0))
        every { taskRepository.updateStatus(1L, TaskStatus.DONE, any()) } returns 1
        every { taskRepository.findById(1L) } returns updated

        StepVerifier.create(
                service.updateStatus(1L, UpdateStatusRequest(TaskStatus.DONE)),
            ).assertNext {
                assertEquals(TaskStatus.DONE, it.status)
            }
            .verifyComplete()
    }

    @Test
    fun `updateStatus errors when not found`() {
        every { taskRepository.updateStatus(1L, TaskStatus.DONE, any()) } returns 0

        StepVerifier.create(
                service.updateStatus(1L, UpdateStatusRequest(TaskStatus.DONE)),
            ).expectError(TaskNotFoundException::class.java)
            .verify()
    }

    @Test
    fun `deleteTask completes`() {
        every { taskRepository.deleteById(1L) } returns 1

        StepVerifier.create(service.deleteTask(1L)).verifyComplete()

        verify { taskRepository.deleteById(1L) }
    }

    @Test
    fun `getTasks applies filter pagination and totals`() {
        every { taskRepository.count(TaskStatus.NEW) } returns 25L
        every { taskRepository.findAll(10, 10, TaskStatus.NEW) } returns
            List(10) { idx ->
                sampleTask.copy(id = idx.toLong() + 1)
            }

        StepVerifier.create(service.getTasks(1, 10, TaskStatus.NEW))
            .assertNext { page ->
                assertEquals(10, page.content.size)
                assertEquals(1, page.page)
                assertEquals(10, page.size)
                assertEquals(25L, page.totalElements)
                assertEquals(3, page.totalPages)
            }
            .verifyComplete()
    }

}
