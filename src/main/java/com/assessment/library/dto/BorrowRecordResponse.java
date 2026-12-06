package com.assessment.library.dto;

import com.assessment.library.enums.BorrowStatus;

import java.time.LocalDate;

public record BorrowRecordResponse(
        Long id,
        Long bookId,
        Long borrowerId,
        LocalDate borrowedDate,
        LocalDate dueDate,
        LocalDate returnedDate,
        BorrowStatus status
) {
}
