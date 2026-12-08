package com.assessment.library.controller;

import com.assessment.library.dto.BookRequest;
import com.assessment.library.dto.BookResponse;
import com.assessment.library.exception.ConflictException;
import com.assessment.library.exception.DuplicateResourceException;
import com.assessment.library.exception.GlobalExceptionHandler;
import com.assessment.library.exception.ResourceNotFoundException;
import com.assessment.library.service.BookService;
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
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookController")
class BookControllerTest {

    @Mock
    private BookService bookService;

    @InjectMocks
    private BookController bookController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private BookResponse bookResponse;
    private BookRequest validRequest;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(bookController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setMessageConverters(new JacksonJsonHttpMessageConverter())
                .build();

        bookResponse = new BookResponse(1L, "Clean Code", "Robert C. Martin", "9780132350884", 5, 5, true);
        validRequest = new BookRequest("Clean Code", "Robert C. Martin", "9780132350884", 5);
    }

    @Nested
    @DisplayName("POST /api/books")
    class CreateBook {

        @Test
        @DisplayName("returns 201 with the created book")
        void createBook_success() throws Exception {
            when(bookService.createBook(any(BookRequest.class))).thenReturn(bookResponse);

            mockMvc.perform(post("/api/books")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.title").value("Clean Code"))
                    .andExpect(jsonPath("$.isbn").value("9780132350884"));
        }

        @Test
        @DisplayName("returns 409 when ISBN already exists")
        void createBook_duplicate_returns409() throws Exception {
            when(bookService.createBook(any(BookRequest.class)))
                    .thenThrow(new DuplicateResourceException("Book record already exists"));

            mockMvc.perform(post("/api/books")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Book record already exists"));
        }

        @Test
        @DisplayName("returns 400 when title is blank")
        void createBook_invalidRequest_returns400() throws Exception {
            BookRequest invalid = new BookRequest("", "Robert C. Martin", "9780132350884", 5);

            mockMvc.perform(post("/api/books")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 400 when ISBN format is invalid")
        void createBook_invalidIsbn_returns400() throws Exception {
            BookRequest invalid = new BookRequest("Clean Code", "Robert C. Martin", "INVALID_ISBN", 5);

            mockMvc.perform(post("/api/books")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalid)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("PUT /api/books/{id}")
    class UpdateBook {

        @Test
        @DisplayName("returns 200 with the updated book")
        void updateBook_success() throws Exception {
            when(bookService.updateBook(eq(1L), any(BookRequest.class))).thenReturn(bookResponse);

            mockMvc.perform(put("/api/books/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.title").value("Clean Code"));
        }

        @Test
        @DisplayName("returns 404 when book does not exist")
        void updateBook_notFound_returns404() throws Exception {
            when(bookService.updateBook(eq(99L), any(BookRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Book record not found"));

            mockMvc.perform(put("/api/books/99")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Book record not found"));
        }

        @Test
        @DisplayName("returns 409 when new total copies are less than borrowed copies")
        void updateBook_conflict_returns409() throws Exception {
            when(bookService.updateBook(eq(1L), any(BookRequest.class)))
                    .thenThrow(new ConflictException("Total copies cannot be less than copies currently borrowed"));

            mockMvc.perform(put("/api/books/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest)))
                    .andExpect(status().isConflict());
        }
    }

    @Nested
    @DisplayName("DELETE /api/books/{id}")
    class DeleteBook {

        @Test
        @DisplayName("returns 204 on successful deletion")
        void deleteBook_success() throws Exception {
            doNothing().when(bookService).deleteBook(1L);

            mockMvc.perform(delete("/api/books/1"))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("returns 404 when book does not exist")
        void deleteBook_notFound_returns404() throws Exception {
            doThrow(new ResourceNotFoundException("Book record not found")).when(bookService).deleteBook(99L);

            mockMvc.perform(delete("/api/books/99"))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("returns 409 when book has active loans")
        void deleteBook_activeLoans_returns409() throws Exception {
            doThrow(new ConflictException("Cannot delete book with active borrow records"))
                    .when(bookService).deleteBook(1L);

            mockMvc.perform(delete("/api/books/1"))
                    .andExpect(status().isConflict());
        }
    }

    @Nested
    @DisplayName("GET /api/books")
    class GetAllBooks {

        @Test
        @DisplayName("returns 200 with a page of books")
        void getAllBooks_success() throws Exception {
            Page<BookResponse> page = new PageImpl<>(List.of(bookResponse), PageRequest.of(0, 10), 1);
            when(bookService.getAllBooks(any())).thenReturn(page);

            mockMvc.perform(get("/api/books"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].title").value("Clean Code"));
        }
    }

    @Nested
    @DisplayName("GET /api/books/search")
    class SearchBooks {

        @Test
        @DisplayName("returns 200 with search results when title is provided")
        void searchBooks_byTitle_success() throws Exception {
            Page<BookResponse> page = new PageImpl<>(List.of(bookResponse), PageRequest.of(0, 10), 1);
            when(bookService.searchBooks(eq("Clean"), any(), any(), any())).thenReturn(page);

            mockMvc.perform(get("/api/books/search").param("title", "Clean"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].title").value("Clean Code"));
        }

        @Test
        @DisplayName("returns 200 with empty page when no parameters given")
        void searchBooks_noParams_returnsEmpty() throws Exception {
            Page<BookResponse> emptyPage = Page.empty(PageRequest.of(0, 20));
            when(bookService.searchBooks(any(), any(), any(), any())).thenReturn(emptyPage);

            mockMvc.perform(get("/api/books/search"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty());
        }
    }
}
