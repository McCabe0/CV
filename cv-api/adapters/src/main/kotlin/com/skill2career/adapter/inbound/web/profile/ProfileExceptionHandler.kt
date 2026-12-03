package com.skill2career.adapter.inbound.web.profile

import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/** What goes wrong saving a profile, as http problems. Only for [ProfileController], and ahead of the api's own. */
@RestControllerAdvice(assignableTypes = [ProfileController::class])
@Order(Ordered.HIGHEST_PRECEDENCE)
class ProfileExceptionHandler {
    /** A rule across fields, eg a job or a summary, that the field checks cannot see. */
    @ExceptionHandler(IllegalArgumentException::class)
    fun refused(refused: IllegalArgumentException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, refused.message ?: "That profile cannot be saved.")
}
