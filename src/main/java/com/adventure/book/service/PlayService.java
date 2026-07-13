package com.adventure.book.service;

import com.adventure.book.dto.GameStateDTO;
import com.adventure.book.entity.BookEntity;

public interface PlayService {

    GameStateDTO startGame(String slug);

    GameStateDTO makeChoice(String slug, Long sessionId, int optionIndex);

    BookEntity getValidBook(String slug);
}
