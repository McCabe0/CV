package com.skill2career.adapter.inbound.web.profile

import com.skill2career.adapter.inbound.web.common.security.ownerId
import com.skill2career.adapter.inbound.web.profile.dto.request.ProfileRequest
import com.skill2career.adapter.inbound.web.profile.dto.response.ProfileResponse
import com.skill2career.adapter.inbound.web.profile.mapper.ProfileMapper
import com.skill2career.application.profile.port.inbound.FindProfileUseCase
import com.skill2career.application.profile.port.inbound.SaveProfileUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** The signed in candidate's own profile. The owner is always the token's subject, never the body. */
@Tag(name = "profile")
@RestController
@RequestMapping("/profile")
@PreAuthorize("hasRole('CANDIDATE')")
class ProfileController(
    private val saveProfile: SaveProfileUseCase,
    private val findProfile: FindProfileUseCase,
) {
    @Operation(summary = "Your profile", description = "404 until you have saved one.")
    @GetMapping
    fun find(
        @AuthenticationPrincipal jwt: Jwt,
    ): ProfileResponse = ProfileMapper.toResponse(findProfile.find(jwt.ownerId()))

    @Operation(summary = "Save your profile", description = "Creates it, or replaces the one you have.")
    @PutMapping
    fun save(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: ProfileRequest,
    ): ProfileResponse = ProfileMapper.toResponse(saveProfile.save(ProfileMapper.toDomain(request, jwt.ownerId())))
}
