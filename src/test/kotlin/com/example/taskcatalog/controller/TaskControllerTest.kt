package com.example.taskcatalog.controller

import com.example.taskcatalog.dto.CreateTaskRequest
import com.example.taskcatalog.dto.PageResponse
import com.example.taskcatalog.dto.TaskResponse
import com.example.taskcatalog.dto.UpdateStatusRequest
import com.example.taskcatalog.exception.GlobalExceptionHandler
import com.example.taskcatalog.exception.TaskNotFoundException
import com.example.taskcatalog.model.TaskStatus
import com.example.taskcatalog.service.TaskService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.reactive.server.WebTestClient
import reactor.core.publisher.Mono
import java.time.LocalDateTime

@WebFluxTest(controllers = [TaskController::class])
@Import(
    GlobalExceptionHandler::class,
    ValidationAutoConfiguration::class,
)
class TaskControllerTest {
    @Autowired
    private lateinit var webTestClient: WebTestClient

    @MockitoBean
    private lateinit var taskService: TaskService

    private val sampleResponse =
        TaskResponse(
            id = 1L,
            title = "Prepare report",
            description = "Monthly financial report",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.of(2026, 3, 26, 12, 0, 0),
            updatedAt = LocalDateTime.of(2026, 3, 26, 12, 0, 0),
        )

    @Test
    fun `POST tasks returns 201`() {
        whenever(taskService.createTask(any<CreateTaskRequest>())).thenReturn(Mono.just(sampleResponse))

        webTestClient
            .post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(CreateTaskRequest(title = "Prepare report", description = "Monthly financial report"))
            .exchange()
            .expectStatus()
            .isCreated
            .expectBody()
            .jsonPath("$.id")
            .isEqualTo(1)
    }

    @Test
    fun `POST tasks returns 400 when title too short`() {
        webTestClient
            .post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(CreateTaskRequest(title = "ab"))
            .exchange()
            .expectStatus()
            .isBadRequest
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("validation_error")
    }

    @Test
    fun `POST tasks returns 400 when title blank`() {
        webTestClient
            .post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title":"   ","description":null}""")
            .exchange()
            .expectStatus()
            .isBadRequest
    }

    @Test
    fun `POST tasks returns 400 when title too long`() {
        val longTitle = "a".repeat(101)
        webTestClient
            .post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(CreateTaskRequest(title = longTitle))
            .exchange()
            .expectStatus()
            .isBadRequest
    }

    @Test
    fun `GET tasks returns 200`() {
        val page =
            PageResponse(
                content = listOf(sampleResponse),
                page = 0,
                size = 10,
                totalElements = 1,
                totalPages = 1,
            )
        whenever(taskService.getTasks(eq(0), eq(10), isNull())).thenReturn(Mono.just(page))

        webTestClient
            .get()
            .uri("/api/tasks?page=0&size=10")
            .exchange()
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$.totalElements")
            .isEqualTo(1)
    }

    @Test
    fun `GET tasks by id returns 404`() {
        whenever(taskService.getTaskById(99L)).thenReturn(Mono.error(TaskNotFoundException(99L)))

        webTestClient
            .get()
            .uri("/api/tasks/99")
            .exchange()
            .expectStatus()
            .isNotFound
    }

    @Test
    fun `PATCH status returns 404 when missing`() {
        whenever(
            taskService.updateStatus(eq(99L), any<UpdateStatusRequest>()),
        ).thenReturn(Mono.error(TaskNotFoundException(99L)))

        webTestClient
            .patch()
            .uri("/api/tasks/99/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(UpdateStatusRequest(TaskStatus.DONE))
            .exchange()
            .expectStatus()
            .isNotFound
    }

    @Test
    fun `DELETE returns 204`() {
        whenever(taskService.deleteTask(eq(1L))).thenReturn(Mono.empty())

        webTestClient.delete().uri("/api/tasks/1").exchange().expectStatus().isNoContent
    }
}
