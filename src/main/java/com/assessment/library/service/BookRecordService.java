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
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookRecordService {

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final BorrowRecordRepository borrowRecordRepository;

    private final BorrowerRecordMapper borrowerRecordMapper;

    private static final String MEMBER_NOT_FOUND = "Member record not found";
    private static final String BOOK_NOT_FOUND = "Book record not found";

    @Value("${library.loan-period-days:14}")
    private int loanPeriodDays;// Define the borrow period in days

    @Transactional
    public String borrowBook(Long bookId, Long memberId) {

        Books book = bookRepository.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException(BOOK_NOT_FOUND));

        Members members = getMemberOrThrow(memberId);

        if(!memberRepository.existsByIdAndActiveTrue(memberId)) {
            throw new ConflictException("Member is not active");
        }

        // Check available copies
        if (book.getAvailableCopies() <= 0) {
            throw new ConflictException("No copies available");
        }

        List<BorrowRecords> existing = borrowRecordRepository
                .findByMemberAndStatus(members, BorrowStatus.BORROWED);

        boolean alreadyBorrowed = existing.stream()
                .anyMatch(br -> br.getBook().getId().equals(bookId));

        if(alreadyBorrowed){
            throw new ConflictException("Book already borrowed by this member");
        }

        BorrowRecords record = BorrowRecords.builder()
                .book(book)
                .member(members)
                .borrowedDate(LocalDate.now())
                .dueDate(LocalDate.now().plusDays(loanPeriodDays))
                .status(BorrowStatus.BORROWED)
                .build();

        book.setAvailableCopies(book.getAvailableCopies() - 1);

        borrowRecordRepository.save(record);
        bookRepository.save(book);

        return "Book borrowed successfully";
    }

    @Transactional
    public String returnBook(Long bookId, Long memberId){

        Members member = getMemberOrThrow(memberId);

        List<BorrowRecords> records = borrowRecordRepository
                .findByMemberAndStatus(member, BorrowStatus.BORROWED);

        BorrowRecords record = records.stream().filter(br -> br.getBook().getId().equals(bookId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(MEMBER_NOT_FOUND));

        record.setStatus(BorrowStatus.RETURNED);
        record.setReturnedDate(LocalDate.now());

        Books book = record.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);

        borrowRecordRepository.save(record);
        bookRepository.save(book);

        return "Book returned successfully";
    }

    @Transactional
    public Page<BorrowRecordResponse> getBorrowedBooksByMember(Long memberId, Pageable pageable) {
        Members members = getMemberOrThrow(memberId);
        return borrowRecordRepository
                .findByMemberAndStatus(members, BorrowStatus.BORROWED, pageable)
                .map(borrowerRecordMapper::toResponse);
    }

    @Transactional
    public Page<BorrowRecordResponse> getBorrowedBooks(BorrowStatus status, Pageable pageable){
        return borrowRecordRepository.findByStatus(status, pageable)
                .map(borrowerRecordMapper::toResponse);
    }

    @Transactional
    public Page<BorrowRecordResponse> getOverdueBooks(Pageable pageable){
        return borrowRecordRepository.findByStatusAndDueDateBefore(BorrowStatus.BORROWED, LocalDate.now().minusDays(loanPeriodDays), pageable)
                .map(borrowerRecordMapper::toResponse);
    }

    private Members getMemberOrThrow(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(MEMBER_NOT_FOUND));
    }
}
