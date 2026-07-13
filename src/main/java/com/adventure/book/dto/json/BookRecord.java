package com.adventure.book.dto.json;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record BookRecord(
        String title,
        String author,
        String difficulty,
        List<String> categories,
        List<SectionRecord> sections
) {}
