package com.example.taskcatalog.exception

import jakarta.validation.ConstraintViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.bind.support.WebExchangeBindException
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.server.ServerWebInputException
import reactor.core.publisher.Mono

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(WebExchangeBindException::class)
    fun handleWebExchangeBind(ex: WebExchangeBindException): Mono<ResponseEntity<ErrorResponse>> {
        val fieldErrors =
            ex.bindingResult.fieldErrors.map { fe ->
                FieldViolation(
                    field = fe.field,
                    message = fe.defaultMessage ?: "invalid",
                )
            }
        val body =
            ErrorResponse(
                code = "validation_error",
                message = "Request validation failed",
                fieldErrors = fieldErrors,
            )
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body))
    }

    @ExceptionHandler(TaskNotFoundException::class)
    fun handleTaskNotFound(ex: TaskNotFoundException): Mono<ResponseEntity<ErrorResponse>> {
        val body =
            ErrorResponse(
                code = "not_found",
                message = ex.message ?: "Task not found",
            )
        return Mono.just(ResponseEntity.status(HttpStatus.NOT_FOUND).body(body))
    }

    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatus(ex: ResponseStatusException): Mono<ResponseEntity<ErrorResponse>> {
        val status = HttpStatus.resolve(ex.statusCode.value()) ?: HttpStatus.INTERNAL_SERVER_ERROR
        val body =
            ErrorResponse(
                code = status.name.lowercase(),
                message = ex.reason ?: status.reasonPhrase,
            )
        return Mono.just(ResponseEntity.status(status).body(body))
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(ex: ConstraintViolationException): Mono<ResponseEntity<ErrorResponse>> {
        val fieldErrors =
            ex.constraintViolations.map { v ->
                val path = v.propertyPath?.toString()?.substringAfterLast('.') ?: "param"
                FieldViolation(field = path, message = v.message)
            }
        val body =
            ErrorResponse(
                code = "validation_error",
                message = "Request validation failed",
                fieldErrors = fieldErrors,
            )
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body))
    }

    @ExceptionHandler(ServerWebInputException::class)
    fun handleServerWebInput(ex: ServerWebInputException): Mono<ResponseEntity<ErrorResponse>> {
        val body =
            ErrorResponse(
                code = "bad_request",
                message = ex.message
            )
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body))
    }
}
