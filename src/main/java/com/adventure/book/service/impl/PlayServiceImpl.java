package com.adventure.book.service.impl;

import com.adventure.book.dto.GameStateDTO;
import com.adventure.book.entity.*;
import com.adventure.book.enums.ConsequenceType;
import com.adventure.book.enums.GameStatus;
import com.adventure.book.enums.SectionType;
import com.adventure.book.exception.GameOverException;
import com.adventure.book.exception.InvalidChoiceException;
import com.adventure.book.exception.InvalidBookException;
import com.adventure.book.exception.SectionNotFoundException;
import com.adventure.book.repository.BookRepository;
import com.adventure.book.service.PlayService;
import com.adventure.book.validation.BookValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Handles the quick play flow (no player registration). Manages in-memory
 * game sessions using ConcurrentHashMap. Each session tracks the player's
 * current section, health, and game status. Supports starting games and
 * making choices with consequence application.
 */
@Service
@RequiredArgsConstructor
public class PlayServiceImpl implements PlayService {

    public static final int MAX_HEALTH = 10;

    private final BookRepository bookRepository;
    private final BookValidator bookValidator;

    private final Map<Long, PlayerSessionEntity> sessions = new ConcurrentHashMap<>();
    private final AtomicInteger sessionCounter = new AtomicInteger(0);
    

    /**
     * Starts a new game session. Validates the book, finds the BEGIN section,
     * creates an in-memory session with full health, and returns the initial
     * game state with available options.
     */
    @Override
    @Transactional
    public GameStateDTO startGame(String slug) {
        BookEntity book = getValidBook(slug);


        SectionEntity beginSection = book.getSections().stream()
                .filter(s -> s.getType() == SectionType.BEGIN)
                .findFirst()
                .orElseThrow(() -> new InvalidBookException(slug, List.of("No BEGIN section found")));

        long sessionId = sessionCounter.incrementAndGet();

        PlayerSessionEntity session = PlayerSessionEntity.builder()
                .id(sessionId)
                .book(book)
                .currentSectionId(String.valueOf(beginSection.getSectionNumber()))
                .health(MAX_HEALTH)
                .status(GameStatus.PLAYING)
                .createdAt(LocalDateTime.now())
                .lastPlayedAt(LocalDateTime.now())
                .build();

        sessions.put(sessionId, session);

        return buildGameState(session, null);
    }

    /**
     * Processes a player's choice: validates session state, applies the
     * chosen option's consequence (if any), checks for death/completion,
     * navigates to the next section, and returns the updated game state.
     */
    @Override
    @Transactional
    public GameStateDTO makeChoice(String slug, Long sessionId, int optionIndex) {
        PlayerSessionEntity session = sessions.get(sessionId);
        if (session == null) {
            throw new InvalidChoiceException("Session not found: " + sessionId);
        }

        if (!session.getBook().getSlug().equals(slug)) {
            throw new InvalidChoiceException("Session does not belong to book: " + slug);
        }

        if (session.getStatus() == GameStatus.DEAD) {
            throw new GameOverException("Player is dead. Game over.");
        }

        if (session.getStatus() == GameStatus.COMPLETED) {
            throw new GameOverException("Game already completed.");
        }

        SectionEntity currentSection = findSection(session.getBook(), session.getCurrentSectionId());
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
            return buildGameState(session, consequenceText);
        }

        SectionEntity nextSection = findSection(session.getBook(), chosen.getGotoId());
        if (nextSection == null) {
            throw new SectionNotFoundException(chosen.getGotoId());
        }

        session.setCurrentSectionId(String.valueOf(nextSection.getSectionNumber()));
        session.setLastPlayedAt(LocalDateTime.now());

        if (nextSection.getType() == SectionType.END) {
            session.setStatus(GameStatus.COMPLETED);
        }

        return buildGameState(session, consequenceText);
    }

    @Override
    @Transactional(readOnly = true)
    public BookEntity getValidBook(String slug) {
        BookEntity book = bookRepository.findBySlug(slug)
                .orElseThrow(() -> new com.adventure.book.exception.BookNotFoundException(slug));

        List<String> errors = bookValidator.validate(book);
        if (!errors.isEmpty()) {
            throw new InvalidBookException(slug, errors);
        }

        return book;
    }

    /** Applies health change from a consequence, clamped to [0, MAX_HEALTH]. */
    private int applyConsequence(ConsequenceEntity consequence, int currentHealth) {
        return switch (consequence.getType()) {
            case LOSE_HEALTH -> Math.max(0, currentHealth - consequence.getValue());
            case GAIN_HEALTH -> Math.min(MAX_HEALTH, currentHealth + consequence.getValue());
        };
    }

    /** Finds a section by its sectionNumber (logical game ID, not DB primary key). */
    private SectionEntity findSection(BookEntity book, String sectionNumber) {
        return book.getSections().stream()
                .filter(s -> String.valueOf(s.getSectionNumber()).equals(sectionNumber))
                .findFirst()
                .orElse(null);
    }

    /** Builds the game state DTO with current section text, options, health, and status. */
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
