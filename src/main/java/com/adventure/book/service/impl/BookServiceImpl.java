package com.adventure.book.service.impl;

import com.adventure.book.dto.BookDetailDTO;
import com.adventure.book.dto.BookSummaryDTO;
import com.adventure.book.dto.CategoryUpdateRequest;
import com.adventure.book.dto.CreateBookRequest;
import com.adventure.book.entity.*;
import com.adventure.book.enums.Category;
import com.adventure.book.enums.ConsequenceType;
import com.adventure.book.enums.Difficulty;
import com.adventure.book.enums.SectionType;
import com.adventure.book.exception.BookNotFoundException;
import com.adventure.book.exception.InvalidBookException;
import com.adventure.book.mapper.BookMapper;
import com.adventure.book.repository.BookRepository;
import com.adventure.book.service.BookService;
import com.adventure.book.specification.BookSpecification;
import com.adventure.book.validation.BookValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * Manages book CRUD operations, search, and on-demand validation.
 * Books are loaded from JSON at startup without validation. This service
 * validates books only when needed (get details, start game). Supports
 * dynamic search with Specification pattern and pagination.
 */
@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository;
    private final BookValidator bookValidator;

    /**
     * Searches books with optional filters (title, author, category, difficulty).
     * Uses Specification pattern to build dynamic queries. Returns paginated results.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<BookSummaryDTO> searchBooks(String title, String author, Category category,
                                             Difficulty difficulty, Pageable pageable) {
        Specification<BookEntity> spec = BookSpecification.build(title, author, category, difficulty);
        return bookRepository.findAll(spec, pageable).map(BookMapper::toSummary);
    }

    /**
     * Returns detailed book info including all sections and options.
     * Validates the book first — throws 422 if the book is invalid.
     */
    @Override
    @Transactional(readOnly = true)
    public BookDetailDTO getBookDetails(String slug) {
        BookEntity book = getValidBook(slug);
        return BookMapper.toDetail(book);
    }

    /**
     * Adds or removes categories from a book. The action field ("ADD" or "REMOVE")
     * determines whether categories are added or removed from the existing set.
     */
    @Override
    @Transactional
    public BookDetailDTO updateCategories(String slug, CategoryUpdateRequest request) {
        BookEntity book = bookRepository.findBySlug(slug)
                .orElseThrow(() -> new BookNotFoundException(slug));

        Set<Category> bookCategories = book.getCategories();
        if ("ADD".equalsIgnoreCase(request.action())) {
            bookCategories.addAll(request.categories());
        } else if ("REMOVE".equalsIgnoreCase(request.action())) {
            bookCategories.removeAll(request.categories());
        }

        book.setCategories(bookCategories);
        BookEntity saved = bookRepository.save(book);
        return BookMapper.toDetail(saved);
    }

    /**
     * Creates a new book from a request. Validates immediately and checks
     * slug uniqueness. Throws 422 if validation fails or slug exists.
     */
    @Override
    @Transactional
    public BookSummaryDTO addBook(CreateBookRequest request) {
        BookEntity book = buildBookEntity(request);

        List<String> errors = bookValidator.validate(book);
        if (!errors.isEmpty()) {
            throw new InvalidBookException(book.getSlug(), errors);
        }

        if (bookRepository.existsBySlug(book.getSlug())) {
            throw new InvalidBookException(book.getSlug(), List.of("Book with this slug already exists"));
        }

        BookEntity saved = bookRepository.save(book);
        return BookMapper.toSummary(saved);
    }

    /**
     * Retrieves a book and validates it. Throws 404 if not found, 422 if invalid.
     * Used by getBookDetails, startGame, and makeChoice as a gatekeeper.
     */
    @Override
    @Transactional(readOnly = true)
    public BookEntity getValidBook(String slug) {
        BookEntity book = bookRepository.findBySlug(slug)
                .orElseThrow(() -> new BookNotFoundException(slug));

        List<String> errors = bookValidator.validate(book);
        if (!errors.isEmpty()) {
            throw new InvalidBookException(slug, errors);
        }

        return book;
    }

    private BookEntity buildBookEntity(CreateBookRequest request) {
        String slug = request.title().toLowerCase().replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");

        BookEntity book = BookEntity.builder()
                .slug(slug)
                .title(request.title())
                .author(request.author())
                .difficulty(request.difficulty())
                .categories(request.categories() != null ? request.categories() : Set.of())
                .build();

        List<SectionEntity> sections = request.sections().stream()
                .map(s -> buildSectionEntity(s, book))
                .toList();
        book.setSections(sections);

        return book;
    }

    private SectionEntity buildSectionEntity(CreateBookRequest.SectionInput input, BookEntity book) {
        SectionEntity section = SectionEntity.builder()
                .sectionNumber(input.sectionNumber())
                .text(input.text())
                .type(SectionType.valueOf(input.type()))
                .book(book)
                .build();

        if (input.options() != null) {
            List<OptionEntity> options = input.options().stream()
                    .map(o -> buildOptionEntity(o, section))
                    .toList();
            section.setOptions(options);
        }

        return section;
    }

    private OptionEntity buildOptionEntity(CreateBookRequest.OptionInput input, SectionEntity section) {
        OptionEntity option = OptionEntity.builder()
                .description(input.description())
                .gotoId(String.valueOf(input.gotoId()))
                .section(section)
                .build();

        if (input.consequence() != null) {
            CreateBookRequest.ConsequenceInput ci = input.consequence();
            ConsequenceEntity consequence = ConsequenceEntity.builder()
                    .type(ConsequenceType.valueOf(ci.type()))
                    .value(ci.value())
                    .text(ci.text())
                    .option(option)
                    .build();
            option.setConsequence(consequence);
        }

        return option;
    }
}
