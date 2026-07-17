package com.adventure.book.service.impl;

import com.adventure.book.dto.BookDetailDTO;
import com.adventure.book.dto.BookSummaryDTO;
import com.adventure.book.dto.CategoryUpdateRequest;
import com.adventure.book.dto.CreateBookRequest;
import com.adventure.book.entity.*;
import com.adventure.book.enums.*;
import com.adventure.book.exception.BookNotFoundException;
import com.adventure.book.exception.InvalidBookException;
import com.adventure.book.repository.BookRepository;
import com.adventure.book.validation.BookValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookServiceImpl")
class BookServiceImplTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private BookValidator bookValidator;

    @InjectMocks
    private BookServiceImpl bookService;

    @Test
    @DisplayName("should return book details for a valid book")
    void getBookDetails_validBook_returnsDetail() {
        BookEntity book = buildValidBook();
        when(bookRepository.findBySlug("test")).thenReturn(Optional.of(book));
        when(bookValidator.validate(book)).thenReturn(List.of());

        BookDetailDTO result = bookService.getBookDetails("test");

        assertThat(result.slug()).isEqualTo("test");
        assertThat(result.title()).isEqualTo("Test Book");
        verify(bookRepository).findBySlug("test");
    }

    @Test
    @DisplayName("should throw 404 when book is not found")
    void getBookDetails_notFound_throwsException() {
        when(bookRepository.findBySlug("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.getBookDetails("missing"))
                .isInstanceOf(BookNotFoundException.class);
    }

    @Test
    @DisplayName("should throw 422 when book fails validation")
    void getBookDetails_invalidBook_throwsException() {
        BookEntity book = buildValidBook();
        when(bookRepository.findBySlug("test")).thenReturn(Optional.of(book));
        when(bookValidator.validate(book)).thenReturn(List.of("No END section"));

        assertThatThrownBy(() -> bookService.getBookDetails("test"))
                .isInstanceOf(InvalidBookException.class);
    }

    @Test
    @DisplayName("should add a category to a book")
    void updateCategories_addCategory_addsToBook() {
        BookEntity book = buildValidBook();
        when(bookRepository.findBySlug("test")).thenReturn(Optional.of(book));
        when(bookRepository.save(any())).thenReturn(book);

        CategoryUpdateRequest request = new CategoryUpdateRequest("ADD", Set.of(Category.SCIENCE));
        bookService.updateCategories("test", request);

        assertThat(book.getCategories()).contains(Category.SCIENCE);
        verify(bookRepository).save(book);
    }

    @Test
    @DisplayName("should remove a category from a book")
    void updateCategories_removeCategory_removesFromBook() {
        BookEntity book = buildValidBook();
        book.getCategories().add(Category.FICTION);
        when(bookRepository.findBySlug("test")).thenReturn(Optional.of(book));
        when(bookRepository.save(any())).thenReturn(book);

        CategoryUpdateRequest request = new CategoryUpdateRequest("REMOVE", Set.of(Category.FICTION));
        bookService.updateCategories("test", request);

        assertThat(book.getCategories()).doesNotContain(Category.FICTION);
    }

    @Test
    @DisplayName("should throw 404 when updating categories of non-existent book")
    void updateCategories_notFound_throwsException() {
        when(bookRepository.findBySlug("missing")).thenReturn(Optional.empty());

        CategoryUpdateRequest request = new CategoryUpdateRequest("ADD", Set.of(Category.FICTION));
        assertThatThrownBy(() -> bookService.updateCategories("missing", request))
                .isInstanceOf(BookNotFoundException.class);
    }

    @Test
    @DisplayName("should save a valid new book")
    void addBook_validRequest_savesBook() {
        CreateBookRequest.SectionInput sectionInput = new CreateBookRequest.SectionInput(
                1, "Begin text", "BEGIN",
                List.of(new CreateBookRequest.OptionInput("Go to end", "100", null)));
        CreateBookRequest request = new CreateBookRequest(
                "New Book", "Author", Difficulty.EASY,
                Set.of(Category.FICTION), List.of(sectionInput));

        when(bookValidator.validate(any())).thenReturn(List.of());
        when(bookRepository.existsBySlug("new-book")).thenReturn(false);
        when(bookRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BookSummaryDTO result = bookService.addBook(request);

        assertThat(result.slug()).isEqualTo("new-book");
        assertThat(result.title()).isEqualTo("New Book");
        verify(bookRepository).save(any());
    }

    @Test
    @DisplayName("should throw 422 when book validation fails on creation")
    void addBook_validationFails_throwsException() {
        CreateBookRequest request = new CreateBookRequest(
                "Bad Book", "Author", Difficulty.EASY,
                Set.of(), List.of());

        when(bookValidator.validate(any())).thenReturn(List.of("No sections"));

        assertThatThrownBy(() -> bookService.addBook(request))
                .isInstanceOf(InvalidBookException.class);
    }

    @Test
    @DisplayName("should throw 422 when slug already exists")
    void addBook_duplicateSlug_throwsException() {
        CreateBookRequest.SectionInput sectionInput = new CreateBookRequest.SectionInput(
                1, "Text", "BEGIN",
                List.of(new CreateBookRequest.OptionInput("Go", "100", null)));
        CreateBookRequest request = new CreateBookRequest(
                "Existing Book", "Author", Difficulty.EASY,
                Set.of(), List.of(sectionInput));

        when(bookValidator.validate(any())).thenReturn(List.of());
        when(bookRepository.existsBySlug("existing-book")).thenReturn(true);

        assertThatThrownBy(() -> bookService.addBook(request))
                .isInstanceOf(InvalidBookException.class)
                .satisfies(ex -> {
                    InvalidBookException ex2 = (InvalidBookException) ex;
                    assertThat(ex2.getValidationErrors()).anyMatch(e -> e.contains("already exists"));
                });
    }

    @Test
    @DisplayName("should return paginated search results using Specification")
    void searchBooks_withFilters_returnsFilteredPage() {
        BookEntity book = buildValidBook();
        Page<BookEntity> page = new PageImpl<>(List.of(book));
        when(bookRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        Page<BookSummaryDTO> result = bookService.searchBooks(
                "Test", "Author", Category.FICTION, Difficulty.EASY, Pageable.unpaged());

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).slug()).isEqualTo("test");
    }

    private BookEntity buildValidBook() {
        SectionEntity begin = SectionEntity.builder()
                .sectionNumber(1).text("Begin").type(SectionType.BEGIN)
                .options(List.of(OptionEntity.builder().description("Go").gotoId("20").build()))
                .build();
        SectionEntity end = SectionEntity.builder()
                .sectionNumber(20).text("End").type(SectionType.END)
                .options(List.of()).build();
        return BookEntity.builder()
                .id(1L).slug("test").title("Test Book").author("Author")
                .difficulty(Difficulty.EASY).categories(new HashSet<>(Set.of(Category.FICTION)))
                .sections(List.of(begin, end)).build();
    }
}
