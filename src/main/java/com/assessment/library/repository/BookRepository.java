package com.assessment.library.repository;

import com.assessment.library.entity.Books;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookRepository extends JpaRepository<Books, Long>, JpaSpecificationExecutor<Books> {

    // Search by partial title match (case insensitive)
    List<Books> findByTitleContainingIgnoreCase(String title);

    // Search by partial author match (case insensitive)
    List<Books> findByAuthorContainingIgnoreCase(String author);

    // Search by partial title and author match (case insensitive)
    List<Books> findByTitleContainingIgnoreCaseAndAuthorContainingIgnoreCase(String title, String author);

    // Search by exact ISBN
    List<Books> findByIsbn(String isbn);

}
