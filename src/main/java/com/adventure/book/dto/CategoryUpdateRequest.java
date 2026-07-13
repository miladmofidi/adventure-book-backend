package com.adventure.book.dto;

import com.adventure.book.enums.Category;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record CategoryUpdateRequest(
        @NotNull(message = "Action is required")
        String action,

        @NotEmpty(message = "Categories cannot be empty")
        Set<Category> categories
) {}
