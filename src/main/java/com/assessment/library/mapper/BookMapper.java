package com.assessment.library.mapper;

import com.assessment.library.dto.BookResponse;
import com.assessment.library.entity.Books;
import org.springframework.stereotype.Component;

@Component
public class BookMapper {
    public BookResponse toResponse(Books book) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.getTotalCopies(),
                book.getAvailableCopies(),
                book.getActive()
        );
    }
}
