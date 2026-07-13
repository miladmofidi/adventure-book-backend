package com.adventure.book.dto;

import com.adventure.book.enums.GameStatus;

import java.util.List;

public record GameStateDTO(
        Long sessionId,
        String currentSectionNumber,
        String text,
        String type,
        List<OptionInfo> options,
        int health,
        int maxHealth,
        boolean playerAlive,
        GameStatus gameStatus,
        String consequenceText
) {
    public record OptionInfo(
            int index,
            String description
    ) {}
}
