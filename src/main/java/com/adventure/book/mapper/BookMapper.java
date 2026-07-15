package com.adventure.book.mapper;

import com.adventure.book.dto.BookDetailDTO;
import com.adventure.book.dto.BookSummaryDTO;
import com.adventure.book.entity.BookEntity;
import com.adventure.book.entity.ConsequenceEntity;
import com.adventure.book.entity.OptionEntity;
import com.adventure.book.entity.SectionEntity;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Maps BookEntity to DTOs (BookSummaryDTO for listings, BookDetailDTO for details).
 * Handles the nested conversion of sections, options, and consequences.
 * Stateless utility class with static methods — no Spring beans needed.
 */
public class BookMapper {

    private BookMapper() {}

    public static BookSummaryDTO toSummary(BookEntity entity) {
        return new BookSummaryDTO(
                entity.getId(),
                entity.getSlug(),
                entity.getTitle(),
                entity.getAuthor(),
                entity.getDifficulty(),
                entity.getCategories()
        );
    }

    public static BookDetailDTO toDetail(BookEntity entity) {
        List<BookDetailDTO.SectionDTO> sectionDTOs = entity.getSections() == null
                ? Collections.emptyList()
                : entity.getSections().stream()
                    .map(BookMapper::toSectionDTO)
                    .toList();

        return new BookDetailDTO(
                entity.getId(),
                entity.getSlug(),
                entity.getTitle(),
                entity.getAuthor(),
                entity.getDifficulty(),
                entity.getCategories(),
                sectionDTOs
        );
    }

    private static BookDetailDTO.SectionDTO toSectionDTO(SectionEntity entity) {
        List<BookDetailDTO.OptionDTO> optionDTOs = entity.getOptions() == null
                ? Collections.emptyList()
                : IntStream.range(0, entity.getOptions().size())
                    .mapToObj(i -> toOptionDTO(entity.getOptions().get(i), i))
                    .toList();

        return new BookDetailDTO.SectionDTO(
                entity.getId(),
                entity.getSectionNumber(),
                entity.getText(),
                entity.getType().name(),
                optionDTOs
        );
    }

    private static BookDetailDTO.OptionDTO toOptionDTO(OptionEntity entity, int index) {
        BookDetailDTO.ConsequenceDTO consequenceDTO = null;
        if (entity.getConsequence() != null) {
            ConsequenceEntity c = entity.getConsequence();
            consequenceDTO = new BookDetailDTO.ConsequenceDTO(
                    c.getType().name(),
                    c.getValue(),
                    c.getText()
            );
        }

        return new BookDetailDTO.OptionDTO(
                index,
                entity.getDescription(),
                entity.getGotoId(),
                consequenceDTO
        );
    }
}
