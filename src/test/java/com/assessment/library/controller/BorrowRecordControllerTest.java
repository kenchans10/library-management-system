package com.assessment.library.controller;

import com.assessment.library.dto.BorrowRecordResponse;
import com.assessment.library.enums.BorrowStatus;
import com.assessment.library.exception.ConflictException;
import com.assessment.library.exception.GlobalExceptionHandler;
import com.assessment.library.exception.ResourceNotFoundException;
import com.assessment.library.service.BookRecordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BorrowRecordController")
class BorrowRecordControllerTest {

    @Mock
    private BookRecordService bookRecordService;

    @InjectMocks
    private BorrowRecordController borrowRecordController;

    private MockMvc mockMvc;
    private BorrowRecordResponse borrowRecordResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(borrowRecordController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setMessageConverters(new JacksonJsonHttpMessageConverter())
                .build();

        borrowRecordResponse = new BorrowRecordResponse(
                1L, 1L, 1L,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 15),
                null,
                BorrowStatus.BORROWED
        );
    }

    @Nested
    @DisplayName("POST /api/borrow-records")
    class BorrowBook {

        @Test
        @DisplayName("returns 200 with success message when borrow succeeds")
        void borrowBook_success() throws Exception {
            when(bookRecordService.borrowBook(1L, 1L)).thenReturn("Book borrowed successfully");

            mockMvc.perform(post("/api/borrow-records")
                            .param("bookId", "1")
                            .param("memberId", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").value("Book borrowed successfully"));
        }

        @Test
        @DisplayName("returns 404 when book is not found")
        void borrowBook_bookNotFound_returns404() throws Exception {
            when(bookRecordService.borrowBook(99L, 1L))
                    .thenThrow(new ResourceNotFoundException("Book record not found"));

            mockMvc.perform(post("/api/borrow-records")
                            .param("bookId", "99")
                            .param("memberId", "1"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Book record not found"));
        }

        @Test
        @DisplayName("returns 404 when member is not found")
        void borrowBook_memberNotFound_returns404() throws Exception {
            when(bookRecordService.borrowBook(1L, 99L))
                    .thenThrow(new ResourceNotFoundException("Member record not found"));

            mockMvc.perform(post("/api/borrow-records")
                            .param("bookId", "1")
                            .param("memberId", "99"))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("returns 409 when no copies are available")
        void borrowBook_noAvailableCopies_returns409() throws Exception {
            when(bookRecordService.borrowBook(1L, 1L))
                    .thenThrow(new ConflictException("No copies available"));

            mockMvc.perform(post("/api/borrow-records")
                            .param("bookId", "1")
                            .param("memberId", "1"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("No copies available"));
        }

        @Test
        @DisplayName("returns 409 when member already borrowed the book")
        void borrowBook_alreadyBorrowed_returns409() throws Exception {
            when(bookRecordService.borrowBook(1L, 1L))
                    .thenThrow(new ConflictException("Book already borrowed by this member"));

            mockMvc.perform(post("/api/borrow-records")
                            .param("bookId", "1")
                            .param("memberId", "1"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Book already borrowed by this member"));
        }

        @Test
        @DisplayName("returns 409 when member is not active")
        void borrowBook_inactiveMember_returns409() throws Exception {
            when(bookRecordService.borrowBook(1L, 1L))
                    .thenThrow(new ConflictException("Member is not active"));

            mockMvc.perform(post("/api/borrow-records")
                            .param("bookId", "1")
                            .param("memberId", "1"))
                    .andExpect(status().isConflict());
        }
    }

    @Nested
    @DisplayName("POST /api/borrow-records/return")
    class ReturnBook {

        @Test
        @DisplayName("returns 200 with success message when return succeeds")
        void returnBook_success() throws Exception {
            when(bookRecordService.returnBook(1L, 1L)).thenReturn("Book returned successfully");

            mockMvc.perform(post("/api/borrow-records/return")
                            .param("bookId", "1")
                            .param("memberId", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").value("Book returned successfully"));
        }

        @Test
        @DisplayName("returns 404 when no active borrow record is found")
        void returnBook_notFound_returns404() throws Exception {
            when(bookRecordService.returnBook(99L, 1L))
                    .thenThrow(new ResourceNotFoundException("Member record not found"));

            mockMvc.perform(post("/api/borrow-records/return")
                            .param("bookId", "99")
                            .param("memberId", "1"))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("GET /api/borrow-records/{memberId}")
    class GetBorrowedBooksByMember {

        @Test
        @DisplayName("returns 200 with the member's borrowed books")
        void getBorrowedBooks_success() throws Exception {
            Page<BorrowRecordResponse> page = new PageImpl<>(
                    List.of(borrowRecordResponse), PageRequest.of(0, 10), 1);
            when(bookRecordService.getBorrowedBooksByMember(eq(1L), any())).thenReturn(page);

            mockMvc.perform(get("/api/borrow-records/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].bookId").value(1))
                    .andExpect(jsonPath("$.content[0].status").value("BORROWED"));
        }

        @Test
        @DisplayName("returns 404 when member is not found")
        void getBorrowedBooks_memberNotFound_returns404() throws Exception {
            when(bookRecordService.getBorrowedBooksByMember(eq(99L), any()))
                    .thenThrow(new ResourceNotFoundException("Member record not found"));

            mockMvc.perform(get("/api/borrow-records/99"))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("GET /api/borrow-records")
    class GetBorrowedBooksByStatus {

        @Test
        @DisplayName("returns 200 with records filtered by status")
        void getBorrowedBooks_byStatus_success() throws Exception {
            Page<BorrowRecordResponse> page = new PageImpl<>(
                    List.of(borrowRecordResponse), PageRequest.of(0, 10), 1);
            when(bookRecordService.getBorrowedBooks(eq(BorrowStatus.BORROWED), any())).thenReturn(page);

            mockMvc.perform(get("/api/borrow-records").param("status", "BORROWED"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].status").value("BORROWED"));
        }
    }

    @Nested
    @DisplayName("GET /api/borrow-records/overdue")
    class GetOverdueBooks {

        @Test
        @DisplayName("returns 200 with overdue records")
        void getOverdueBooks_success() throws Exception {
            Page<BorrowRecordResponse> page = new PageImpl<>(
                    List.of(borrowRecordResponse), PageRequest.of(0, 10), 1);
            when(bookRecordService.getOverdueBooks(any())).thenReturn(page);

            mockMvc.perform(get("/api/borrow-records/overdue"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].bookId").value(1));
        }
    }
}
