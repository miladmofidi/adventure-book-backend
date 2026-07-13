package com.adventure.book.dto;

import com.adventure.book.enums.Category;
import com.adventure.book.enums.Difficulty;

import java.util.Set;

public record BookSummaryDTO(
        Long id,
        String slug,
        String title,
        String author,
        Difficulty difficulty,
        Set<Category> categories
) {}
