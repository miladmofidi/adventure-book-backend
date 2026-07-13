package com.adventure.book.service.impl;

import com.adventure.book.dto.GameStateDTO;
import com.adventure.book.entity.*;
import com.adventure.book.enums.ConsequenceType;
import com.adventure.book.enums.GameStatus;
import com.adventure.book.enums.SectionType;
import com.adventure.book.exception.*;
import com.adventure.book.repository.BookRepository;
import com.adventure.book.repository.PlayerRepository;
import com.adventure.book.repository.PlayerSessionRepository;
import com.adventure.book.service.PlayerService;
import com.adventure.book.validation.BookValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PlayerServiceImpl implements PlayerService {

    public static final int MAX_HEALTH = 10;

    private final PlayerRepository playerRepository;
    private final PlayerSessionRepository sessionRepository;
    private final BookRepository bookRepository;
    private final BookValidator bookValidator;

    @Override
    @Transactional
    public Map<String, Object> createPlayer(String name) {
        PlayerEntity player = PlayerEntity.builder()
                .name(name)
                .build();
        PlayerEntity saved = playerRepository.save(player);
        return Map.of(
                "id", saved.getId(),
                "name", saved.getName(),
                "createdAt", saved.getCreatedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getPlayer(Long playerId) {
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new BookNotFoundException("Player not found: " + playerId));
        return Map.of(
                "id", player.getId(),
                "name", player.getName(),
                "createdAt", player.getCreatedAt()
        );
    }

    @Override
    @Transactional
    public GameStateDTO startSession(Long playerId, String slug) {
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new BookNotFoundException("Player not found: " + playerId));

        BookEntity book = getValidBook(slug);

        sessionRepository.findByPlayerIdAndBookIdAndStatus(playerId, book.getId(), GameStatus.PLAYING)
                .ifPresent(s -> {
                    throw new InvalidChoiceException("Player already has an active session for this book");
                });

        SectionEntity beginSection = book.getSections().stream()
                .filter(s -> s.getType() == SectionType.BEGIN)
                .findFirst()
                .orElseThrow(() -> new InvalidBookException(slug, List.of("No BEGIN section found")));

        PlayerSessionEntity session = PlayerSessionEntity.builder()
                .player(player)
                .book(book)
                .currentSectionId(String.valueOf(beginSection.getSectionNumber()))
                .health(MAX_HEALTH)
                .status(GameStatus.PLAYING)
                .build();

        PlayerSessionEntity saved = sessionRepository.save(session);
        return buildGameState(saved, null);
    }

    @Override
    @Transactional
    public GameStateDTO makeChoice(Long playerId, String slug, int optionIndex) {
        BookEntity book = getValidBook(slug);

        PlayerSessionEntity session = sessionRepository.findByPlayerIdAndBookIdAndStatus(
                        playerId, book.getId(), GameStatus.PLAYING)
                .orElseThrow(() -> new InvalidChoiceException("No active session found"));

        if (session.getStatus() == GameStatus.DEAD) {
            throw new GameOverException("Player is dead. Game over.");
        }

        if (session.getStatus() == GameStatus.COMPLETED) {
            throw new GameOverException("Game already completed.");
        }

        SectionEntity currentSection = findSection(book, session.getCurrentSectionId());

        if (currentSection == null) {
            throw new SectionNotFoundException(session.getCurrentSectionId());
        }

        if (currentSection.getType() == SectionType.END) {
            throw new GameOverException("Game already completed.");
        }

        if (currentSection.getOptions() == null || optionIndex >= currentSection.getOptions().size() || optionIndex < 0) {
            throw new InvalidChoiceException("Invalid option index: " + optionIndex);
        }

        OptionEntity chosen = currentSection.getOptions().get(optionIndex);
        ConsequenceEntity consequence = chosen.getConsequence();

        String consequenceText = null;
        if (consequence != null) {
            consequenceText = consequence.getText();
            session.setHealth(applyConsequence(consequence, session.getHealth()));
        }

        if (session.getHealth() <= 0) {
            session.setHealth(0);
            session.setStatus(GameStatus.DEAD);
            session.setLastPlayedAt(LocalDateTime.now());
            sessionRepository.save(session);
            return buildGameState(session, consequenceText);
        }

        SectionEntity nextSection = findSection(book, chosen.getGotoId());
        if (nextSection == null) {
            throw new SectionNotFoundException(chosen.getGotoId());
        }

        session.setCurrentSectionId(String.valueOf(nextSection.getSectionNumber()));
        session.setLastPlayedAt(LocalDateTime.now());

        if (nextSection.getType() == SectionType.END) {
            session.setStatus(GameStatus.COMPLETED);
        }

        sessionRepository.save(session);
        return buildGameState(session, consequenceText);
    }

    @Override
    @Transactional
    public Map<String, Object> saveSession(Long playerId, String slug) {
        BookEntity book = bookRepository.findBySlug(slug)
                .orElseThrow(() -> new BookNotFoundException(slug));

        PlayerSessionEntity session = sessionRepository.findByPlayerIdAndBookIdAndStatus(
                        playerId, book.getId(), GameStatus.PLAYING)
                .orElseThrow(() -> new InvalidChoiceException("No active session to save"));

        session.setLastPlayedAt(LocalDateTime.now());
        sessionRepository.save(session);

        return Map.of(
                "message", "Session saved",
                "sessionId", session.getId(),
                "slug", slug,
                "currentSectionNumber", session.getCurrentSectionId(),
                "health", session.getHealth()
        );
    }

    @Override
    @Transactional
    public GameStateDTO resumeSession(Long playerId, String slug) {
        BookEntity book = bookRepository.findBySlug(slug)
                .orElseThrow(() -> new BookNotFoundException(slug));

        PlayerSessionEntity session = sessionRepository.findByPlayerIdAndBookIdAndStatus(
                        playerId, book.getId(), GameStatus.PLAYING)
                .orElseThrow(() -> new InvalidChoiceException("No saved session to resume"));

        return buildGameState(session, null);
    }

    private int applyConsequence(ConsequenceEntity consequence, int currentHealth) {
        return switch (consequence.getType()) {
            case LOSE_HEALTH -> Math.max(0, currentHealth - consequence.getValue());
            case GAIN_HEALTH -> Math.min(MAX_HEALTH, currentHealth + consequence.getValue());
        };
    }

    private SectionEntity findSection(BookEntity book, String sectionNumber) {
        return book.getSections().stream()
                .filter(s -> String.valueOf(s.getSectionNumber()).equals(sectionNumber))
                .findFirst()
                .orElse(null);
    }

    private BookEntity getValidBook(String slug) {
        BookEntity book = bookRepository.findBySlug(slug)
                .orElseThrow(() -> new BookNotFoundException(slug));

        List<String> errors = bookValidator.validate(book);
        if (!errors.isEmpty()) {
            throw new InvalidBookException(slug, errors);
        }

        return book;
    }

    private GameStateDTO buildGameState(PlayerSessionEntity session, String consequenceText) {
        BookEntity book = session.getBook();
        SectionEntity section = findSection(book, session.getCurrentSectionId());

        List<GameStateDTO.OptionInfo> options = Collections.emptyList();
        if (section != null && section.getOptions() != null) {
            options = section.getOptions().stream()
                    .map(o -> new GameStateDTO.OptionInfo(
                            section.getOptions().indexOf(o),
                            o.getDescription()
                    ))
                    .toList();
        }

        String sectionType = section != null ? section.getType().name() : "UNKNOWN";
        String sectionText = section != null ? section.getText() : "";

        return new GameStateDTO(
                session.getId(),
                session.getCurrentSectionId(),
                sectionText,
                sectionType,
                options,
                session.getHealth(),
                MAX_HEALTH,
                session.getHealth() > 0,
                session.getStatus(),
                consequenceText
        );
    }
}
