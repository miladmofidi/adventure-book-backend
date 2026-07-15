package com.adventure.book.entity;

import com.adventure.book.enums.GameStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Tracks an active or saved game session for a player on a specific book.
 * Stores the current section, health, game status (PLAYING/DEAD/COMPLETED),
 * and timestamps. Used by the PlayerController flow for persistent sessions.
 */
@Entity
@Table(name = "player_sessions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerSessionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id")
    @JsonIgnore
    private PlayerEntity player;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id")
    @JsonIgnore
    private BookEntity book;

    private String currentSectionId;

    private int health;

    @Enumerated(EnumType.STRING)
    private GameStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime lastPlayedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        lastPlayedAt = LocalDateTime.now();
    }
}
