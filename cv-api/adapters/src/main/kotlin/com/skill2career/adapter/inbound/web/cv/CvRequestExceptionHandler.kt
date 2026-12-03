package com.skill2career.adapter.inbound.web.cv

import com.skill2career.application.profile.exception.ProfileNotFound
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/** What goes wrong asking for a CV, as http problems. Only for [CvRequestController], and ahead of the api's own. */
@RestControllerAdvice(assignableTypes = [CvRequestController::class])
@Order(Ordered.HIGHEST_PRECEDENCE)
class CvRequestExceptionHandler {
    @ExceptionHandler(ProfileNotFound::class)
    fun needsProfile(): ProblemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Save your profile before asking for a CV.")

    @ExceptionHandler(IllegalStateException::class)
    fun notWaiting(): ProblemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "This CV request is not waiting for answers.")

    @ExceptionHandler(IllegalArgumentException::class)
    fun badAnswers(refused: IllegalArgumentException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, refused.message ?: "Those answers cannot be taken.")
}
