package com.example.taskcatalog.dto

import com.example.taskcatalog.model.TaskStatus
import jakarta.validation.constraints.NotNull

data class UpdateStatusRequest(
    @field:NotNull(message = "status must not be null")
    val status: TaskStatus?,
)
