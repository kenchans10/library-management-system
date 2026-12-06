package com.assessment.library.entity;

import com.assessment.library.enums.BorrowStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BorrowRecords extends BaseEntity{
    @Schema(description = "Primary key", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(description = "The book that was borrowed", required = true)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Books book;

    @Schema(description = "The member who borrowed the book", required = true)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Members member;

    @Schema(description = "The date and time when the book was borrowed", example = "2024-06-01", required = true)
    @Column(name = "borrow_date", nullable = false)
    private LocalDate borrowedDate;

    @Schema(description = "The date and time when the book is due to be returned", example = "2024-06-15", required = true)
    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Schema(description = "The date and time when the book was returned", example = "2024-06-15")
    @Column(name = "return_date")
    private LocalDate returnedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BorrowStatus status; // "borrowed" or "returned"
}
