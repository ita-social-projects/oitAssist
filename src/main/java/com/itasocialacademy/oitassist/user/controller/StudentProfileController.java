package com.itasocialacademy.oitassist.user.controller;

import com.itasocialacademy.oitassist.core.web.ErrorResponse;
import com.itasocialacademy.oitassist.user.dao.dto.request.StudentProfileRequestDTO;
import com.itasocialacademy.oitassist.user.dao.dto.response.StudentProfileResponseDTO;
import com.itasocialacademy.oitassist.user.service.interfaces.StudentProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Student Profile v1", description = "Operations related to the current student's profile")
public class StudentProfileController {
    private final StudentProfileService studentProfileService;

    @GetMapping("/profile/student")
    @Operation(
        summary = "Get current student profile",
        description = "Returns the authenticated student's profile. "
            + "If the profile has not been filled out yet, returns an empty DTO with isCompleted = false.")
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Student profile retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = StudentProfileResponseDTO.class))),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - token is missing or invalid",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - requires USER role",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(
            responseCode = "404",
            description = "Associated school not found",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<StudentProfileResponseDTO> getProfile() {
        return ResponseEntity.ok(studentProfileService.getCurrentStudentProfile());
    }

    @PutMapping("/profile/student")
    @Operation(
        summary = "Create or update current student profile",
        description = "Saves or updates (upsert) the authenticated student's school, grades, and supervising teacher.")
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Student profile saved successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = StudentProfileResponseDTO.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Validation failed or participatingGrade < actualGrade",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - token is missing or invalid",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - requires USER role",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(
            responseCode = "404",
            description = "User or school not found",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<StudentProfileResponseDTO> updateProfile(
        @Valid @RequestBody StudentProfileRequestDTO request) {
        return ResponseEntity.ok(studentProfileService.updateCurrentStudentProfile(request));
    }
}
