package com.adventure.book.controller;

import com.adventure.book.dto.GameStateDTO;
import com.adventure.book.service.PlayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for quick game play (no player registration).
 * Provides endpoints to start a game and make choices using in-memory
 * sessions. Session IDs are returned on start and used for subsequent choices.
 */
@RestController
@RequestMapping("/api/play")
@RequiredArgsConstructor
@Tag(name = "Play", description = "Game play endpoints")
public class PlayController {

    private final PlayService playService;

    @PostMapping("/{slug}/start")
    @Operation(summary = "Start a new game for a book")
    public ResponseEntity<GameStateDTO> startGame(@PathVariable String slug) {
        return ResponseEntity.ok(playService.startGame(slug));
    }

    @PostMapping("/{slug}/choose")
    @Operation(summary = "Make a choice in the current game")
    public ResponseEntity<GameStateDTO> makeChoice(
            @PathVariable String slug,
            @Parameter(description = "Session ID from the start response") Long sessionId,
            @Parameter(description = "Option index to choose (0-based)") Integer optionIndex) {
        return ResponseEntity.ok(playService.makeChoice(slug, sessionId, optionIndex));
    }
}
