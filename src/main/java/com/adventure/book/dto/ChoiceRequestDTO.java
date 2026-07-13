package com.adventure.book.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ChoiceRequestDTO(
        @NotNull(message = "Session ID is required")
        Long sessionId,

        @NotNull(message = "Option index is required")
        @Min(value = 0, message = "Option index must be non-negative")
        Integer optionIndex
) {}
