package com.adventure.book.service;

import com.adventure.book.dto.*;
import com.adventure.book.entity.BookEntity;
import com.adventure.book.enums.Category;
import com.adventure.book.enums.Difficulty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BookService {

    Page<BookSummaryDTO> searchBooks(String title, String author, Category category,
                                      Difficulty difficulty, Pageable pageable);

    BookDetailDTO getBookDetails(String slug);

    BookDetailDTO updateCategories(String slug, CategoryUpdateRequest request);

    BookSummaryDTO addBook(CreateBookRequest request);

    BookEntity getValidBook(String slug);
}
