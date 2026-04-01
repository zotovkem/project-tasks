package com.example.taskcatalog.service

import com.example.taskcatalog.dto.CreateTaskRequest
import com.example.taskcatalog.dto.PageResponse
import com.example.taskcatalog.dto.TaskResponse
import com.example.taskcatalog.dto.UpdateStatusRequest
import com.example.taskcatalog.exception.TaskNotFoundException
import com.example.taskcatalog.model.Task
import com.example.taskcatalog.model.TaskStatus
import com.example.taskcatalog.repository.TaskRepository
import com.example.taskcatalog.repository.TaskRepositoryImpl
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import reactor.core.publisher.Mono.fromRunnable
import reactor.core.scheduler.Schedulers
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Service
class TaskServiceImpl(private final val taskRepository: TaskRepository) :TaskService {
    private val dbScheduler = Schedulers.boundedElastic()

    override fun createTask(request: CreateTaskRequest): Mono<TaskResponse> =
        Mono
            .fromCallable {
                val now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
                val task =
                    Task(
                        id = TaskRepositoryImpl.NEW_ID,
                        title = request.title.trim(),
                        description = normalizeDescription(request.description),
                        status = TaskStatus.NEW,
                        createdAt = now,
                        updatedAt = now,
                    )
                taskRepository.save(task)
            }.subscribeOn(dbScheduler)
            .map { it.toResponse() }

    override fun getTaskById(id: Long): Mono<TaskResponse> =
        Mono
            .fromCallable {
                taskRepository.findById(id) ?: throw TaskNotFoundException(id)
            }.subscribeOn(dbScheduler)
            .map { it.toResponse() }

    override fun getTasks(page: Int, size: Int, status: TaskStatus?): Mono<PageResponse<TaskResponse>> = Mono.fromCallable {
        val offset = page * size
        val totalElements = taskRepository.count(status)
        val content =
            taskRepository
                .findAll(offset, size, status)
                .map { it.toResponse() }
        val totalPages =
            if (totalElements == 0L) {
                0
            } else {
                ((totalElements + size - 1) / size).toInt()
            }
        PageResponse(
            content = content,
            page = page,
            size = size,
            totalElements = totalElements,
            totalPages = totalPages,
        )
    }.subscribeOn(dbScheduler)

    override fun updateStatus(
        id: Long,
        request: UpdateStatusRequest,
    ): Mono<TaskResponse> =
        Mono
            .fromCallable {
                val status = request.status!!
                val now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
                val affected = taskRepository.updateStatus(id, status, now)
                if (affected == 0) throw TaskNotFoundException(id)
                taskRepository.findById(id)!!.toResponse()
            }.subscribeOn(dbScheduler)

    override fun deleteTask(id: Long): Mono<Void> =
        fromRunnable<Void> { taskRepository.deleteById(id) }
            .subscribeOn(dbScheduler)

    private fun normalizeDescription(raw: String?): String? {
        if (raw == null) return null
        val t = raw.trim()
        return t.ifEmpty { null }
    }

    private fun Task.toResponse(): TaskResponse =
        TaskResponse(
            id = id,
            title = title,
            description = description,
            status = status,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
}
