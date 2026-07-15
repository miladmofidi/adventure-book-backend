package com.adventure.book.controller;

import com.adventure.book.dto.GameStateDTO;
import com.adventure.book.service.PlayerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for player-scoped game sessions. Requires player creation
 * first, then provides endpoints for session lifecycle: start, choose,
 * save, and resume. Sessions are persisted to the database.
 */
@RestController
@RequestMapping("/api/players")
@RequiredArgsConstructor
@Tag(name = "Players", description = "Player management endpoints")
public class PlayerController {

    private final PlayerService playerService;

    @PostMapping
    @Operation(summary = "Create a new player")
    public ResponseEntity<Map<String, Object>> createPlayer(
            @Parameter(description = "Player name") @RequestParam String name) {
        return ResponseEntity.status(HttpStatus.CREATED).body(playerService.createPlayer(name));
    }

    @GetMapping("/{playerId}")
    @Operation(summary = "Get player info")
    public ResponseEntity<Map<String, Object>> getPlayer(
            @Parameter(description = "Player ID") @PathVariable Long playerId) {
        return ResponseEntity.ok(playerService.getPlayer(playerId));
    }

    @PostMapping("/{playerId}/sessions/{slug}/start")
    @Operation(summary = "Start a game session for a player")
    public ResponseEntity<GameStateDTO> startSession(
            @Parameter(description = "Player ID") @PathVariable Long playerId,
            @Parameter(description = "Book slug") @PathVariable String slug) {
        return ResponseEntity.ok(playerService.startSession(playerId, slug));
    }

    @PostMapping("/{playerId}/sessions/{slug}/choose")
    @Operation(summary = "Make a choice in a player's session")
    public ResponseEntity<GameStateDTO> makeChoice(
            @Parameter(description = "Player ID") @PathVariable Long playerId,
            @Parameter(description = "Book slug") @PathVariable String slug,
            @Parameter(description = "Option index to choose (0-based)") Integer optionIndex) {
        return ResponseEntity.ok(playerService.makeChoice(playerId, slug, optionIndex));
    }

    @PostMapping("/{playerId}/sessions/{slug}/save")
    @Operation(summary = "Save current game progress")
    public ResponseEntity<Map<String, Object>> saveSession(
            @Parameter(description = "Player ID") @PathVariable Long playerId,
            @Parameter(description = "Book slug") @PathVariable String slug) {
        return ResponseEntity.ok(playerService.saveSession(playerId, slug));
    }

    @PostMapping("/{playerId}/sessions/{slug}/resume")
    @Operation(summary = "Resume a saved game")
    public ResponseEntity<GameStateDTO> resumeSession(
            @Parameter(description = "Player ID") @PathVariable Long playerId,
            @Parameter(description = "Book slug") @PathVariable String slug) {
        return ResponseEntity.ok(playerService.resumeSession(playerId, slug));
    }
}
