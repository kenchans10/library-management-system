package com.assessment.library.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record MemberUpdateRequest(
        @NotBlank(message = "Name is required") String name,
        @Email(message = "Email must be valid") String email
) {}