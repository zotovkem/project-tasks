package com.example.taskcatalog.dto

import com.fasterxml.jackson.annotation.JsonInclude
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@JsonInclude(JsonInclude.Include.NON_NULL)
data class CreateTaskRequest(
    @field:NotBlank(message = "title must not be blank")
    @field:Size(min = 3, max = 100, message = "title must be between 3 and 100 characters")
    val title: String,
    @field:Size(max = 2000, message = "description must be at most 2000 characters")
    val description: String? = null,
)
