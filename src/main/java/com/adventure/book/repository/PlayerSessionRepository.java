package com.adventure.book.repository;

import com.adventure.book.entity.PlayerSessionEntity;
import com.adventure.book.enums.GameStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlayerSessionRepository extends JpaRepository<PlayerSessionEntity, Long> {
    Optional<PlayerSessionEntity> findByIdAndPlayerId(Long sessionId, Long playerId);

    Optional<PlayerSessionEntity> findByPlayerIdAndBookIdAndStatus(Long playerId, Long bookId, GameStatus status);
}
