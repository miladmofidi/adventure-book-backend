package com.adventure.book.mapper;

import com.adventure.book.dto.BookDetailDTO;
import com.adventure.book.dto.BookSummaryDTO;
import com.adventure.book.entity.*;
import com.adventure.book.enums.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("BookMapper")
class BookMapperTest {

    @Test
    @DisplayName("should map all fields from entity to summary DTO")
    void toSummary_mapsAllFields() {
        BookEntity entity = BookEntity.builder()
                .id(1L).slug("test-book").title("Test Book")
                .author("Author").difficulty(Difficulty.MEDIUM)
                .categories(Set.of(Category.FICTION, Category.HORROR))
                .sections(List.of()).build();

        BookSummaryDTO dto = BookMapper.toSummary(entity);

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.slug()).isEqualTo("test-book");
        assertThat(dto.title()).isEqualTo("Test Book");
        assertThat(dto.author()).isEqualTo("Author");
        assertThat(dto.difficulty()).isEqualTo(Difficulty.MEDIUM);
        assertThat(dto.categories()).containsExactlyInAnyOrder(Category.FICTION, Category.HORROR);
    }

    @Test
    @DisplayName("should map nested sections, options, and consequences to detail DTO")
    void toDetail_mapsAllFieldsIncludingSections() {
        ConsequenceEntity consequence = ConsequenceEntity.builder()
                .type(ConsequenceType.LOSE_HEALTH).value(3).text("Lost health").build();
        OptionEntity option = OptionEntity.builder()
                .description("Choose this").gotoId("20").consequence(consequence).build();
        SectionEntity section = SectionEntity.builder()
                .id(1L).sectionNumber(1).text("Section text")
                .type(SectionType.BEGIN).options(List.of(option)).build();
        BookEntity entity = BookEntity.builder()
                .id(1L).slug("test").title("Test").author("Author")
                .difficulty(Difficulty.EASY).categories(Set.of(Category.ADVENTURE))
                .sections(List.of(section)).build();

        BookDetailDTO dto = BookMapper.toDetail(entity);

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.slug()).isEqualTo("test");
        assertThat(dto.sections()).hasSize(1);
        assertThat(dto.sections().get(0).sectionNumber()).isEqualTo(1);
        assertThat(dto.sections().get(0).type()).isEqualTo("BEGIN");
        assertThat(dto.sections().get(0).options()).hasSize(1);
        assertThat(dto.sections().get(0).options().get(0).gotoId()).isEqualTo("20");
        assertThat(dto.sections().get(0).options().get(0).consequence()).isNotNull();
        assertThat(dto.sections().get(0).options().get(0).consequence().value()).isEqualTo(3);
    }

    @Test
    @DisplayName("should map option without consequence as null consequence DTO")
    void toDetail_optionWithoutConsequence_returnsNullConsequence() {
        OptionEntity option = OptionEntity.builder()
                .description("Safe choice").gotoId("100").consequence(null).build();
        SectionEntity section = SectionEntity.builder()
                .id(1L).sectionNumber(1).text("Text").type(SectionType.NODE)
                .options(List.of(option)).build();
        BookEntity entity = BookEntity.builder()
                .id(1L).slug("test").title("Test").author("A")
                .difficulty(Difficulty.EASY).categories(Set.of())
                .sections(List.of(section)).build();

        BookDetailDTO dto = BookMapper.toDetail(entity);

        assertThat(dto.sections().get(0).options().get(0).consequence()).isNull();
    }

    @Test
    @DisplayName("should return empty sections list when entity sections are null")
    void toDetail_nullSections_returnsEmptyList() {
        BookEntity entity = BookEntity.builder()
                .id(1L).slug("test").title("Test").author("A")
                .difficulty(Difficulty.EASY).categories(Set.of())
                .sections(null).build();

        BookDetailDTO dto = BookMapper.toDetail(entity);

        assertThat(dto.sections()).isEmpty();
    }

    @Test
    @DisplayName("should return empty options list when section options are null")
    void toDetail_sectionWithNullOptions_returnsEmptyOptions() {
        SectionEntity section = SectionEntity.builder()
                .id(1L).sectionNumber(1).text("Text").type(SectionType.END)
                .options(null).build();
        BookEntity entity = BookEntity.builder()
                .id(1L).slug("test").title("Test").author("A")
                .difficulty(Difficulty.EASY).categories(Set.of())
                .sections(List.of(section)).build();

        BookDetailDTO dto = BookMapper.toDetail(entity);

        assertThat(dto.sections().get(0).options()).isEmpty();
    }
}
