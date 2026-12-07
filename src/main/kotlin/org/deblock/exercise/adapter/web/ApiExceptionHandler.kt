package org.deblock.exercise.adapter.web

import org.deblock.exercise.domain.SuppliersUnavailableException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.validation.BindException
import org.springframework.validation.FieldError
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(BindException::class)
    fun handleInvalidRequest(e: BindException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid flight search request").apply {
            setProperty("errors", e.bindingResult.fieldErrors.associate { it.field to it.toMessage() })
        }

    @ExceptionHandler(SuppliersUnavailableException::class)
    fun handleSuppliersUnavailable(e: SuppliersUnavailableException): ProblemDetail =
        ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE).apply { detail = e.message }

    // conversion failures carry Spring's internal message, which is not meant for API clients
    private fun FieldError.toMessage(): String =
        if (isBindingFailure) "invalid value '$rejectedValue'" else defaultMessage ?: "is invalid"
}
