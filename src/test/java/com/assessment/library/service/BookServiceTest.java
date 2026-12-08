package com.assessment.library.service;

import com.assessment.library.dto.BookRequest;
import com.assessment.library.dto.BookResponse;
import com.assessment.library.entity.Books;
import com.assessment.library.enums.BorrowStatus;
import com.assessment.library.exception.ConflictException;
import com.assessment.library.exception.DuplicateResourceException;
import com.assessment.library.exception.ResourceNotFoundException;
import com.assessment.library.mapper.BookMapper;
import com.assessment.library.repository.BookRepository;
import com.assessment.library.repository.BorrowRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookService")
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private BorrowRecordRepository borrowRecordRepository;

    @Mock
    private BookMapper bookMapper;

    @InjectMocks
    private BookService bookService;

    private Books book;
    private BookRequest bookRequest;
    private BookResponse bookResponse;

    @BeforeEach
    void setUp() {
        book = new Books();
        book.setId(1L);
        book.setTitle("Clean Code");
        book.setAuthor("Robert C. Martin");
        book.setIsbn("9780132350884");
        book.setTotalCopies(5);
        book.setAvailableCopies(5);
        book.setActive(true);

        bookRequest = new BookRequest("Clean Code", "Robert C. Martin", "9780132350884", 5);
        bookResponse = new BookResponse(1L, "Clean Code", "Robert C. Martin", "9780132350884", 5, 5, true);
    }

    @Nested
    @DisplayName("createBook")
    class CreateBook {

        @Test
        @DisplayName("creates and returns a book when ISBN is unique")
        void createBook_success() {
            when(bookRepository.findByIsbn("9780132350884")).thenReturn(Collections.emptyList());
            when(bookRepository.save(any(Books.class))).thenReturn(book);
            when(bookMapper.toResponse(book)).thenReturn(bookResponse);

            BookResponse result = bookService.createBook(bookRequest);

            assertThat(result).isEqualTo(bookResponse);
            ArgumentCaptor<Books> captor = ArgumentCaptor.forClass(Books.class);
            verify(bookRepository).save(captor.capture());
            Books saved = captor.getValue();
            assertThat(saved.getTitle()).isEqualTo("Clean Code");
            assertThat(saved.getAvailableCopies()).isEqualTo(5);
            assertThat(saved.getActive()).isTrue();
        }

        @Test
        @DisplayName("throws DuplicateResourceException when ISBN already exists")
        void createBook_duplicateIsbn_throws() {
            when(bookRepository.findByIsbn("9780132350884")).thenReturn(List.of(book));

            assertThatThrownBy(() -> bookService.createBook(bookRequest))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessage("Book record already exists");

            verify(bookRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("updateBook")
    class UpdateBook {

        @Test
        @DisplayName("updates a book successfully")
        void updateBook_success() {
            Books updated = new Books();
            updated.setId(1L);
            updated.setTitle("Clean Code");
            updated.setAuthor("Robert C. Martin");
            updated.setIsbn("9780132350884");
            updated.setTotalCopies(5);
            updated.setAvailableCopies(5);
            updated.setActive(true);

            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
            when(bookRepository.save(any(Books.class))).thenReturn(updated);
            when(bookMapper.toResponse(updated)).thenReturn(bookResponse);

            BookResponse result = bookService.updateBook(1L, bookRequest);

            assertThat(result).isEqualTo(bookResponse);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when book is not found")
        void updateBook_notFound_throws() {
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookService.updateBook(99L, bookRequest))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Book record not found");
        }

        @Test
        @DisplayName("throws ConflictException when new totalCopies is less than currently borrowed")
        void updateBook_copiesTooLow_throws() {
            // 2 copies are currently borrowed (total=5, available=3)
            book.setAvailableCopies(3);
            BookRequest smallRequest = new BookRequest("Clean Code", "Robert C. Martin", "9780132350884", 1);

            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

            assertThatThrownBy(() -> bookService.updateBook(1L, smallRequest))
                    .isInstanceOf(ConflictException.class)
                    .hasMessage("Total copies cannot be less than copies currently borrowed");
        }
    }

    @Nested
    @DisplayName("deleteBook")
    class DeleteBook {

        @Test
        @DisplayName("deletes a book when no active borrow records exist")
        void deleteBook_success() {
            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
            when(borrowRecordRepository.existsByBookIdAndStatusIn(eq(1L), any())).thenReturn(false);

            bookService.deleteBook(1L);

            verify(bookRepository).delete(book);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when book is not found")
        void deleteBook_notFound_throws() {
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookService.deleteBook(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Book record not found");

            verify(bookRepository, never()).delete(any(Books.class));
        }

        @Test
        @DisplayName("throws ConflictException when active borrow records exist")
        void deleteBook_activeLoan_throws() {
            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
            when(borrowRecordRepository.existsByBookIdAndStatusIn(eq(1L), any())).thenReturn(true);

            assertThatThrownBy(() -> bookService.deleteBook(1L))
                    .isInstanceOf(ConflictException.class)
                    .hasMessage("Cannot delete book with active borrow records");

            verify(bookRepository, never()).delete(any(Books.class));
        }
    }

    @Nested
    @DisplayName("getAllBooks")
    class GetAllBooks {

        @Test
        @DisplayName("returns a page of books")
        void getAllBooks_returnsPage() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Books> booksPage = new PageImpl<>(List.of(book));
            when(bookRepository.findAll(pageable)).thenReturn(booksPage);
            when(bookMapper.toResponse(book)).thenReturn(bookResponse);

            Page<BookResponse> result = bookService.getAllBooks(pageable);

            assertThat(result.getContent()).containsExactly(bookResponse);
        }
    }

    @Nested
    @DisplayName("searchBooks")
    class SearchBooks {

        @Test
        @DisplayName("returns empty page when no search parameters given")
        void searchBooks_noParams_returnsEmpty() {
            Pageable pageable = PageRequest.of(0, 10);

            Page<BookResponse> result = bookService.searchBooks(null, null, null, pageable);

            assertThat(result.isEmpty()).isTrue();
            verify(bookRepository, never()).findAll(any(Specification.class), any(Pageable.class));
        }

        @Test
        @DisplayName("searches by title when title is provided")
        void searchBooks_byTitle_delegatesToRepository() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Books> booksPage = new PageImpl<>(List.of(book));
            when(bookRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(booksPage);
            when(bookMapper.toResponse(book)).thenReturn(bookResponse);

            Page<BookResponse> result = bookService.searchBooks("Clean", null, null, pageable);

            assertThat(result.getContent()).containsExactly(bookResponse);
        }

        @Test
        @DisplayName("searches by ISBN when ISBN is provided")
        void searchBooks_byIsbn_delegatesToRepository() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Books> booksPage = new PageImpl<>(List.of(book));
            when(bookRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(booksPage);
            when(bookMapper.toResponse(book)).thenReturn(bookResponse);

            Page<BookResponse> result = bookService.searchBooks(null, null, "9780132350884", pageable);

            assertThat(result.getContent()).containsExactly(bookResponse);
        }

        @Test
        @DisplayName("searches by author when author is provided")
        void searchBooks_byAuthor_delegatesToRepository() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Books> booksPage = new PageImpl<>(List.of(book));
            when(bookRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(booksPage);
            when(bookMapper.toResponse(book)).thenReturn(bookResponse);

            Page<BookResponse> result = bookService.searchBooks(null, "Martin", null, pageable);

            assertThat(result.getContent()).containsExactly(bookResponse);
        }
    }
}
