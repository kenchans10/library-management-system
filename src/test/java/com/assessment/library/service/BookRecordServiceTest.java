package com.assessment.library.service;

import com.assessment.library.dto.BorrowRecordResponse;
import com.assessment.library.entity.Books;
import com.assessment.library.entity.BorrowRecords;
import com.assessment.library.entity.Members;
import com.assessment.library.enums.BorrowStatus;
import com.assessment.library.exception.ConflictException;
import com.assessment.library.exception.ResourceNotFoundException;
import com.assessment.library.mapper.BorrowerRecordMapper;
import com.assessment.library.repository.BookRepository;
import com.assessment.library.repository.BorrowRecordRepository;
import com.assessment.library.repository.MemberRepository;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookRecordService")
class BookRecordServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private BorrowRecordRepository borrowRecordRepository;

    @Mock
    private BorrowerRecordMapper borrowerRecordMapper;

    @InjectMocks
    private BookRecordService bookRecordService;

    private Books book;
    private Members member;
    private BorrowRecords borrowRecord;
    private BorrowRecordResponse borrowRecordResponse;

    @BeforeEach
    void setUp() {
        // Inject the @Value field that Spring would normally populate
        ReflectionTestUtils.setField(bookRecordService, "loanPeriodDays", 14);

        book = new Books();
        book.setId(1L);
        book.setTitle("Clean Code");
        book.setAuthor("Robert C. Martin");
        book.setIsbn("9780132350884");
        book.setTotalCopies(5);
        book.setAvailableCopies(3);
        book.setActive(true);

        member = new Members();
        member.setId(1L);
        member.setName("Alice Smith");
        member.setEmail("alice@example.com");
        member.setActive(true);

        borrowRecord = BorrowRecords.builder()
                .id(1L)
                .book(book)
                .member(member)
                .borrowedDate(LocalDate.now())
                .dueDate(LocalDate.now().plusDays(14))
                .status(BorrowStatus.BORROWED)
                .build();

        borrowRecordResponse = new BorrowRecordResponse(
                1L, 1L, 1L,
                LocalDate.now(), LocalDate.now().plusDays(14), null,
                BorrowStatus.BORROWED
        );
    }

    @Nested
    @DisplayName("borrowBook")
    class BorrowBook {

        @Test
        @DisplayName("creates a borrow record and decrements available copies on success")
        void borrowBook_success() {
            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(memberRepository.existsByIdAndActiveTrue(1L)).thenReturn(true);
            when(borrowRecordRepository.findByMemberAndStatus(member, BorrowStatus.BORROWED))
                    .thenReturn(Collections.emptyList());
            when(borrowRecordRepository.save(any(BorrowRecords.class))).thenReturn(borrowRecord);
            when(bookRepository.save(any(Books.class))).thenReturn(book);

            String result = bookRecordService.borrowBook(1L, 1L);

            assertThat(result).isEqualTo("Book borrowed successfully");

            ArgumentCaptor<Books> bookCaptor = ArgumentCaptor.forClass(Books.class);
            verify(bookRepository).save(bookCaptor.capture());
            assertThat(bookCaptor.getValue().getAvailableCopies()).isEqualTo(2);

            ArgumentCaptor<BorrowRecords> recordCaptor = ArgumentCaptor.forClass(BorrowRecords.class);
            verify(borrowRecordRepository).save(recordCaptor.capture());
            assertThat(recordCaptor.getValue().getStatus()).isEqualTo(BorrowStatus.BORROWED);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when book does not exist")
        void borrowBook_bookNotFound_throws() {
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookRecordService.borrowBook(99L, 1L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Book record not found");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when member does not exist")
        void borrowBook_memberNotFound_throws() {
            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
            when(memberRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookRecordService.borrowBook(1L, 99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Member record not found");
        }

        @Test
        @DisplayName("throws ConflictException when member is not active")
        void borrowBook_inactiveMember_throws() {
            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(memberRepository.existsByIdAndActiveTrue(1L)).thenReturn(false);

            assertThatThrownBy(() -> bookRecordService.borrowBook(1L, 1L))
                    .isInstanceOf(ConflictException.class)
                    .hasMessage("Member is not active");
        }

        @Test
        @DisplayName("throws ConflictException when no copies are available")
        void borrowBook_noAvailableCopies_throws() {
            book.setAvailableCopies(0);
            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(memberRepository.existsByIdAndActiveTrue(1L)).thenReturn(true);

            assertThatThrownBy(() -> bookRecordService.borrowBook(1L, 1L))
                    .isInstanceOf(ConflictException.class)
                    .hasMessage("No copies available");
        }

        @Test
        @DisplayName("throws ConflictException when member already borrowed the same book")
        void borrowBook_alreadyBorrowed_throws() {
            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(memberRepository.existsByIdAndActiveTrue(1L)).thenReturn(true);
            when(borrowRecordRepository.findByMemberAndStatus(member, BorrowStatus.BORROWED))
                    .thenReturn(List.of(borrowRecord));

            assertThatThrownBy(() -> bookRecordService.borrowBook(1L, 1L))
                    .isInstanceOf(ConflictException.class)
                    .hasMessage("Book already borrowed by this member");
        }
    }

    @Nested
    @DisplayName("returnBook")
    class ReturnBook {

        @Test
        @DisplayName("marks record as returned and increments available copies")
        void returnBook_success() {
            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(borrowRecordRepository.findByMemberAndStatus(member, BorrowStatus.BORROWED))
                    .thenReturn(List.of(borrowRecord));
            when(borrowRecordRepository.save(any(BorrowRecords.class))).thenReturn(borrowRecord);
            when(bookRepository.save(any(Books.class))).thenReturn(book);

            String result = bookRecordService.returnBook(1L, 1L);

            assertThat(result).isEqualTo("Book returned successfully");

            ArgumentCaptor<BorrowRecords> recordCaptor = ArgumentCaptor.forClass(BorrowRecords.class);
            verify(borrowRecordRepository).save(recordCaptor.capture());
            assertThat(recordCaptor.getValue().getStatus()).isEqualTo(BorrowStatus.RETURNED);
            assertThat(recordCaptor.getValue().getReturnedDate()).isEqualTo(LocalDate.now());

            ArgumentCaptor<Books> bookCaptor = ArgumentCaptor.forClass(Books.class);
            verify(bookRepository).save(bookCaptor.capture());
            assertThat(bookCaptor.getValue().getAvailableCopies()).isEqualTo(4);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when member does not exist")
        void returnBook_memberNotFound_throws() {
            when(memberRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookRecordService.returnBook(1L, 99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Member record not found");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when no matching borrow record is found")
        void returnBook_noMatchingRecord_throws() {
            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(borrowRecordRepository.findByMemberAndStatus(member, BorrowStatus.BORROWED))
                    .thenReturn(Collections.emptyList());

            assertThatThrownBy(() -> bookRecordService.returnBook(99L, 1L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Member record not found");
        }
    }

    @Nested
    @DisplayName("getBorrowedBooksByMember")
    class GetBorrowedBooksByMember {

        @Test
        @DisplayName("returns paged borrow records for the member")
        void getBorrowedBooksByMember_success() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<BorrowRecords> page = new PageImpl<>(List.of(borrowRecord));
            when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
            when(borrowRecordRepository.findByMemberAndStatus(member, BorrowStatus.BORROWED, pageable))
                    .thenReturn(page);
            when(borrowerRecordMapper.toResponse(borrowRecord)).thenReturn(borrowRecordResponse);

            Page<BorrowRecordResponse> result = bookRecordService.getBorrowedBooksByMember(1L, pageable);

            assertThat(result.getContent()).containsExactly(borrowRecordResponse);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when member does not exist")
        void getBorrowedBooksByMember_memberNotFound_throws() {
            when(memberRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookRecordService.getBorrowedBooksByMember(99L, PageRequest.of(0, 10)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("getBorrowedBooks")
    class GetBorrowedBooks {

        @Test
        @DisplayName("returns paged records filtered by status")
        void getBorrowedBooks_byStatus() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<BorrowRecords> page = new PageImpl<>(List.of(borrowRecord));
            when(borrowRecordRepository.findByStatus(BorrowStatus.BORROWED, pageable)).thenReturn(page);
            when(borrowerRecordMapper.toResponse(borrowRecord)).thenReturn(borrowRecordResponse);

            Page<BorrowRecordResponse> result = bookRecordService.getBorrowedBooks(BorrowStatus.BORROWED, pageable);

            assertThat(result.getContent()).containsExactly(borrowRecordResponse);
        }
    }

    @Nested
    @DisplayName("getOverdueBooks")
    class GetOverdueBooks {

        @Test
        @DisplayName("returns paged records that are past due date")
        void getOverdueBooks_success() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<BorrowRecords> page = new PageImpl<>(List.of(borrowRecord));
            when(borrowRecordRepository.findByStatusAndDueDateBefore(
                    eq(BorrowStatus.BORROWED), any(LocalDate.class), eq(pageable)))
                    .thenReturn(page);
            when(borrowerRecordMapper.toResponse(borrowRecord)).thenReturn(borrowRecordResponse);

            Page<BorrowRecordResponse> result = bookRecordService.getOverdueBooks(pageable);

            assertThat(result.getContent()).containsExactly(borrowRecordResponse);
        }
    }
}
