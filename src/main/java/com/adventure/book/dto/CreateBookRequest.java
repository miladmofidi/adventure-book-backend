package com.adventure.book.dto;

import com.adventure.book.enums.Category;
import com.adventure.book.enums.Difficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Set;

public record CreateBookRequest(
        @NotBlank(message = "Title is required")
        String title,

        @NotBlank(message = "Author is required")
        String author,

        @NotNull(message = "Difficulty is required")
        Difficulty difficulty,

        Set<Category> categories,

        @NotEmpty(message = "Sections cannot be empty")
        List<SectionInput> sections
) {
    public record SectionInput(
            @NotNull(message = "Section number is required")
            Integer sectionNumber,

            @NotBlank(message = "Section text is required")
            String text,

            @NotNull(message = "Section type is required")
            String type,

            List<OptionInput> options
    ) {}

    public record OptionInput(
            @NotBlank(message = "Option description is required")
            String description,

            @NotNull(message = "Option gotoId is required")
            String gotoId,

            ConsequenceInput consequence
    ) {}

    public record ConsequenceInput(
            @NotNull(message = "Consequence type is required")
            String type,

            @NotNull(message = "Consequence value is required")
            Integer value,

            String text
    ) {}
}
