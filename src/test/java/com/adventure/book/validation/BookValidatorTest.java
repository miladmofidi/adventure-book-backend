package com.adventure.book.validation;

import com.adventure.book.entity.BookEntity;
import com.adventure.book.entity.OptionEntity;
import com.adventure.book.entity.SectionEntity;
import com.adventure.book.enums.Difficulty;
import com.adventure.book.enums.SectionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("BookValidator")
class BookValidatorTest {

    private BookValidator validator;

    @BeforeEach
    void setUp() {
        validator = new BookValidator();
    }

    @Test
    @DisplayName("should return no errors for a structurally valid book")
    void validate_validBook_returnsNoErrors() {
        BookEntity book = buildValidBook();
        List<String> errors = validator.validate(book);
        assertThat(errors).isEmpty();
    }

    @Test
    @DisplayName("should return error when sections are null")
    void validate_nullSections_returnsNoSectionsError() {
        BookEntity book = BookEntity.builder()
                .slug("test").title("Test").author("Author")
                .difficulty(Difficulty.EASY).categories(Set.of())
                .sections(null).build();
        List<String> errors = validator.validate(book);
        assertThat(errors).containsExactly("Book has no sections");
    }

    @Test
    @DisplayName("should return error when sections list is empty")
    void validate_emptySections_returnsNoSectionsError() {
        BookEntity book = BookEntity.builder()
                .slug("test").title("Test").author("Author")
                .difficulty(Difficulty.EASY).categories(Set.of())
                .sections(List.of()).build();
        List<String> errors = validator.validate(book);
        assertThat(errors).containsExactly("Book has no sections");
    }

    @Test
    @DisplayName("should return error when book has no BEGIN section")
    void validate_noBeginSection_returnsError() {
        SectionEntity end = SectionEntity.builder()
                .sectionNumber(100).text("End").type(SectionType.END)
                .options(List.of()).build();
        BookEntity book = buildBookWithSections(List.of(end));
        List<String> errors = validator.validate(book);
        assertThat(errors).contains("Book has no beginning section");
    }

    @Test
    @DisplayName("should return error when book has more than one BEGIN section")
    void validate_multipleBeginSections_returnsError() {
        SectionEntity begin1 = SectionEntity.builder()
                .sectionNumber(1).text("Begin 1").type(SectionType.BEGIN)
                .options(List.of(buildOption("20"))).build();
        SectionEntity begin2 = SectionEntity.builder()
                .sectionNumber(2).text("Begin 2").type(SectionType.BEGIN)
                .options(List.of(buildOption("20"))).build();
        SectionEntity end = SectionEntity.builder()
                .sectionNumber(100).text("End").type(SectionType.END)
                .options(List.of()).build();
        BookEntity book = buildBookWithSections(List.of(begin1, begin2, end));
        List<String> errors = validator.validate(book);
        assertThat(errors).contains("Book has more than one beginning section");
    }

    @Test
    @DisplayName("should return error when book has no END section")
    void validate_noEndSection_returnsError() {
        SectionEntity begin = SectionEntity.builder()
                .sectionNumber(1).text("Begin").type(SectionType.BEGIN)
                .options(List.of(buildOption("20"))).build();
        SectionEntity node = SectionEntity.builder()
                .sectionNumber(20).text("Node").type(SectionType.NODE)
                .options(List.of(buildOption("1"))).build();
        BookEntity book = buildBookWithSections(List.of(begin, node));
        List<String> errors = validator.validate(book);
        assertThat(errors).contains("Book has no ending section");
    }

    @Test
    @DisplayName("should return error when section numbers are not unique")
    void validate_duplicateSectionNumbers_returnsError() {
        SectionEntity s1 = SectionEntity.builder()
                .sectionNumber(1).text("A").type(SectionType.BEGIN)
                .options(List.of(buildOption("20"))).build();
        SectionEntity s2 = SectionEntity.builder()
                .sectionNumber(1).text("B").type(SectionType.NODE)
                .options(List.of(buildOption("1"))).build();
        SectionEntity end = SectionEntity.builder()
                .sectionNumber(100).text("End").type(SectionType.END)
                .options(List.of()).build();
        BookEntity book = buildBookWithSections(List.of(s1, s2, end));
        List<String> errors = validator.validate(book);
        assertThat(errors).contains("Duplicate section number: 1");
    }

    @Test
    @DisplayName("should return error when non-END section has no options")
    void validate_nonEndSectionWithoutOptions_returnsError() {
        SectionEntity begin = SectionEntity.builder()
                .sectionNumber(1).text("Begin").type(SectionType.BEGIN)
                .options(List.of(buildOption("20"))).build();
        SectionEntity nodeNoOptions = SectionEntity.builder()
                .sectionNumber(20).text("Node").type(SectionType.NODE)
                .options(List.of()).build();
        SectionEntity end = SectionEntity.builder()
                .sectionNumber(100).text("End").type(SectionType.END)
                .options(List.of()).build();
        BookEntity book = buildBookWithSections(List.of(begin, nodeNoOptions, end));
        List<String> errors = validator.validate(book);
        assertThat(errors).contains("Section 20: non-ending section must have at least one option");
    }

    @Test
    @DisplayName("should return error when gotoId references non-existent section")
    void validate_invalidGotoId_returnsError() {
        SectionEntity begin = SectionEntity.builder()
                .sectionNumber(1).text("Begin").type(SectionType.BEGIN)
                .options(List.of(buildOption("999"))).build();
        SectionEntity end = SectionEntity.builder()
                .sectionNumber(100).text("End").type(SectionType.END)
                .options(List.of()).build();
        BookEntity book = buildBookWithSections(List.of(begin, end));
        List<String> errors = validator.validate(book);
        assertThat(errors).contains("Section 1: option references non-existent section 999");
    }

    @Test
    @DisplayName("should collect and return all validation errors at once")
    void validate_multipleErrors_returnsAll() {
        SectionEntity node = SectionEntity.builder()
                .sectionNumber(1).text("Node").type(SectionType.NODE)
                .options(List.of()).build();
        BookEntity book = buildBookWithSections(List.of(node));
        List<String> errors = validator.validate(book);
        assertThat(errors).hasSizeGreaterThanOrEqualTo(2);
    }

    private BookEntity buildValidBook() {
        SectionEntity begin = SectionEntity.builder()
                .sectionNumber(1).text("Begin").type(SectionType.BEGIN)
                .options(List.of(buildOption("20"))).build();
        SectionEntity node = SectionEntity.builder()
                .sectionNumber(20).text("Node").type(SectionType.NODE)
                .options(List.of(buildOption("100"))).build();
        SectionEntity end = SectionEntity.builder()
                .sectionNumber(100).text("End").type(SectionType.END)
                .options(List.of()).build();
        return buildBookWithSections(List.of(begin, node, end));
    }

    private BookEntity buildBookWithSections(List<SectionEntity> sections) {
        return BookEntity.builder()
                .slug("test").title("Test").author("Author")
                .difficulty(Difficulty.EASY).categories(Set.of())
                .sections(sections).build();
    }

    private OptionEntity buildOption(String gotoId) {
        return OptionEntity.builder()
                .description("Option").gotoId(gotoId).build();
    }
}
