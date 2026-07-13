package com.adventure.book.dto.json;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record SectionRecord(
        @JsonProperty("id") int sectionNumber,
        String text,
        String type,
        List<OptionRecord> options
) {}
