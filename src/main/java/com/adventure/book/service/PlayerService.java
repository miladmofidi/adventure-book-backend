package com.adventure.book.service;

import com.adventure.book.dto.GameStateDTO;

import java.util.Map;

public interface PlayerService {

    Map<String, Object> createPlayer(String name);

    Map<String, Object> getPlayer(Long playerId);

    GameStateDTO startSession(Long playerId, String slug);

    GameStateDTO makeChoice(Long playerId, String slug, int optionIndex);

    Map<String, Object> saveSession(Long playerId, String slug);

    GameStateDTO resumeSession(Long playerId, String slug);
}
