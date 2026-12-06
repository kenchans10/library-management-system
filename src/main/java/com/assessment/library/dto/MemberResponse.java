package com.assessment.library.dto;

public record MemberResponse(
        Long id,
        String name,
        String email,
        Boolean active
) {}