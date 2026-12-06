package com.assessment.library.mapper;

import com.assessment.library.dto.BorrowRecordResponse;
import com.assessment.library.entity.BorrowRecords;
import org.springframework.stereotype.Component;

@Component
public class BorrowerRecordMapper {

    public BorrowRecordResponse toResponse(BorrowRecords borrowerRecord) {
        return new BorrowRecordResponse(
                borrowerRecord.getId(),
                borrowerRecord.getBook().getId(),
                borrowerRecord.getMember().getId(),
                borrowerRecord.getBorrowedDate() != null ? borrowerRecord.getBorrowedDate() : null,
                borrowerRecord.getDueDate() != null ? borrowerRecord.getDueDate() : null,
                borrowerRecord.getReturnedDate() != null ? borrowerRecord.getReturnedDate() : null,
                borrowerRecord.getStatus()
        );
    }
}
