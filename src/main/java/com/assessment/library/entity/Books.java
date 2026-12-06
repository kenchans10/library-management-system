package com.assessment.library.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SQLDelete(sql = "UPDATE books SET active = false WHERE id = ?")
@SQLRestriction("active = true")
public class Books extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Primary key", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Book title", example = "The Great Gatsby", required = true)
    private String title;

    @Schema(description = "Book author", example = "F. Scott Fitzgerald", required = true)
    private String author;

    @Schema(description = "Book ISBN number", example = "9789833258482", required = true)
    private String isbn;

    @Column(name = "total_copies", nullable = false)
    @Schema(description = "Total number of copies", example = "5", required = true)
    private Integer totalCopies;

    @Column(name = "available_copies", nullable = false)
    @Schema(description = "Number of available copies", example = "3", required = true)
    private Integer availableCopies;

    @Column(nullable = false)
    private Boolean active; // 0 for inactive, 1 for active
}
