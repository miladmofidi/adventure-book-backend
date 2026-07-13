package com.adventure.book.dto;

import com.adventure.book.enums.Category;
import com.adventure.book.enums.Difficulty;

import java.util.List;
import java.util.Set;

public record BookDetailDTO(
        Long id,
        String slug,
        String title,
        String author,
        Difficulty difficulty,
        Set<Category> categories,
        List<SectionDTO> sections
) {
    public record SectionDTO(
            Long id,
            int sectionNumber,
            String text,
            String type,
            List<OptionDTO> options
    ) {}

    public record OptionDTO(
            int index,
            String description,
            String gotoId,
            ConsequenceDTO consequence
    ) {}

    public record ConsequenceDTO(
            String type,
            int value,
            String text
    ) {}
}
