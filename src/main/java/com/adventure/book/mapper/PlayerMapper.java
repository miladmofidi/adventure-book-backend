package com.adventure.book.mapper;

import com.adventure.book.entity.PlayerEntity;
import com.adventure.book.entity.PlayerSessionEntity;

import java.util.Map;

public class PlayerMapper {

    private PlayerMapper() {}

    public static Map<String, Object> toPlayerInfo(PlayerEntity player) {
        return Map.of(
                "id", player.getId(),
                "name", player.getName(),
                "createdAt", player.getCreatedAt()
        );
    }

    public static Map<String, Object> toSessionInfo(PlayerSessionEntity session) {
        return Map.of(
                "id", session.getId(),
                "bookId", session.getBook().getId(),
                "currentSectionId", session.getCurrentSectionId(),
                "health", session.getHealth(),
                "status", session.getStatus(),
                "lastPlayedAt", session.getLastPlayedAt()
        );
    }
}
