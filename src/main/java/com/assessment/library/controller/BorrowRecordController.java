package com.assessment.library.controller;

import com.assessment.library.dto.BorrowRecordResponse;
import com.assessment.library.entity.BorrowRecords;
import com.assessment.library.enums.BorrowStatus;
import com.assessment.library.service.BookRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("api/borrow-records")
@Tag(name = "Borrower Records", description = "Operations for managing borrower information")
public class BorrowRecordController {

    private final BookRecordService borrowService;

    @Operation(summary = "Create a new borrow record")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Borrow record created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid borrow record data"),
            @ApiResponse(responseCode = "409", description = "Borrow record already exists")
    })
    @PostMapping
    public String borrowBook(@RequestParam Long bookId,
                             @RequestParam Long memberId) {
        return borrowService.borrowBook(bookId, memberId);
    }

    @Operation(summary = "Update a borrow record to mark a book as returned")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Borrow record updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid borrow record data"),
            @ApiResponse(responseCode = "409", description = "Borrow record not found")
    })
    @PostMapping("/return")
    public String returnBook(@RequestParam Long bookId,
                             @RequestParam Long memberId) {
        return borrowService.returnBook(bookId, memberId);
    }

    @Operation(summary = "Search for borrow records",
            description = "Searches for borrow records by member ID." )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Borrow records retrieved successfully")
    })
    @GetMapping("/{memberId}")
    public Page<BorrowRecordResponse> getBorrowedBooks(@PathVariable Long memberId, Pageable pageable) {
        return borrowService.getBorrowedBooksByMember(memberId, pageable);
    }

    @Operation(summary = "Search for borrow records",
            description = "Searches for borrow records by status." )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Borrow records retrieved successfully")
    })
    @GetMapping
    public Page<BorrowRecordResponse> getBorrowedBooks(@RequestParam(required = false) BorrowStatus status, Pageable pageable) {
        return borrowService.getBorrowedBooks(status, pageable);
    }

    @Operation(summary = "Search for borrow records",
            description = "Searches for borrow records by overdue status." )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Borrow records retrieved successfully")
    })
    @GetMapping("/overdue")
    public Page<BorrowRecordResponse> getOverdueBooks(Pageable pageable) {
        return borrowService.getOverdueBooks(pageable);
    }
}
