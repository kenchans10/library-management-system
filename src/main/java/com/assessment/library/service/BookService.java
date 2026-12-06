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
import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final BookMapper bookMapper;

    private static final List<BorrowStatus> ACTIVE_LOAN_STATUSES =
            List.of(BorrowStatus.BORROWED);

    // Create
    @Transactional
    public BookResponse createBook(BookRequest request) {
        // optionally check ISBN uniqueness
        if (!bookRepository.findByIsbn(request.isbn()).isEmpty()) {
            throw new DuplicateResourceException("Book record already exists");
        }

        Books book = new Books();
        book.setTitle(request.title());
        book.setAuthor(request.author());
        book.setIsbn(request.isbn());
        book.setTotalCopies(request.totalCopies());
        // when creating new book, available copies = totalCopies
        book.setAvailableCopies(request.totalCopies());
        book.setActive(true);

        Books saved = bookRepository.save(book);
        return bookMapper.toResponse(saved);
    }

    // Update
    @Transactional
    public BookResponse updateBook(Long id, BookRequest request) {
        Books book = bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book record not found"));

        int borrowed = book.getTotalCopies() - book.getAvailableCopies();
        if (request.totalCopies() < borrowed) {
            throw new ConflictException("Total copies cannot be less than copies currently borrowed");
        }

        book.setTitle(request.title());
        book.setAuthor(request.author());
        book.setIsbn(request.isbn());
        book.setTotalCopies(request.totalCopies());
        book.setAvailableCopies(request.totalCopies() - borrowed);

        Books saved = bookRepository.save(book);
        return bookMapper.toResponse(saved);
    }

    // Delete
    @Transactional
    public void deleteBook(Long id) {
        Books books = bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book record not found"));

        if(borrowRecordRepository.existsByBookIdAndStatusIn(id, ACTIVE_LOAN_STATUSES)) {
            throw new ConflictException("Cannot delete book with active borrow records");
        }

        bookRepository.delete(books);
    }

    @Transactional
    public Page<BookResponse> getAllBooks(Pageable pageable) {
        return bookRepository.findAll(pageable).map(bookMapper::toResponse);
    }

    public Page<BookResponse> searchBooks(
            String title,
            String author,
            String isbn,
            Pageable pageable) {

        boolean hasIsbn = isbn != null && !isbn.isBlank();
        boolean hasTitle = title != null && !title.isBlank();
        boolean hasAuthor = author != null && !author.isBlank();

        if (!hasIsbn && !hasTitle && !hasAuthor) {
            return Page.empty(pageable);
        }

        Specification<Books> spec = (root, q, cb) -> {
            if (hasIsbn) {
                return cb.equal(root.get("isbn"), isbn.trim());
            }
            List<Predicate> predicates = new ArrayList<>();
            if (hasTitle) {
                predicates.add(cb.like(cb.lower(root.get("title")),
                        "%" + escapeLike(title.trim().toLowerCase()) + "%", '\\'));
            }
            if (hasAuthor) {
                predicates.add(cb.like(cb.lower(root.get("author")),
                        "%" + escapeLike(author.trim().toLowerCase()) + "%", '\\'));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return bookRepository.findAll(spec, pageable).map(bookMapper::toResponse);
    }

    private String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

}
