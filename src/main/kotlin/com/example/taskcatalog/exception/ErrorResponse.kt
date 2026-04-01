package com.example.taskcatalog.exception

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ErrorResponse(
    val code: String,
    val message: String,
    val fieldErrors: List<FieldViolation>? = null,
)

data class FieldViolation(
    val field: String,
    val message: String,
)
