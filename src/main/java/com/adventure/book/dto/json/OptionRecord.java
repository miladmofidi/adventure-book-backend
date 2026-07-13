package com.adventure.book.dto.json;

public record OptionRecord(
        String description,
        String gotoId,
        ConsequenceRecord consequence
) {}
