package com.adventure.book.controller;

import com.adventure.book.dto.*;
import com.adventure.book.enums.Category;
import com.adventure.book.enums.Difficulty;
import com.adventure.book.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for book management. Provides endpoints for listing/searching
 * books (paginated), getting book details (with on-demand validation), updating
 * categories, and adding new books via API.
 */
@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
@Tag(name = "Books", description = "Book management endpoints")
public class BookController {

    private final BookService bookService;

    @GetMapping
    @Operation(summary = "List/search books with optional filters and pagination")
    public ResponseEntity<Page<BookSummaryDTO>> listBooks(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) Difficulty difficulty,
            @ParameterObject @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(bookService.searchBooks(title, author, category, difficulty, pageable));
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get book details (422 if book is invalid)")
    public ResponseEntity<BookDetailDTO> getBookDetails(@PathVariable String slug) {
        return ResponseEntity.ok(bookService.getBookDetails(slug));
    }

    @PatchMapping("/{slug}/categories")
    @Operation(summary = "Add or remove categories from a book")
    public ResponseEntity<BookDetailDTO> updateCategories(
            @PathVariable String slug,
            @Valid @RequestBody CategoryUpdateRequest request) {
        return ResponseEntity.ok(bookService.updateCategories(slug, request));
    }

    @PostMapping
    @Operation(summary = "Add a new book (validates immediately)")
    public ResponseEntity<BookSummaryDTO> addBook(@Valid @RequestBody CreateBookRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookService.addBook(request));
    }
}
