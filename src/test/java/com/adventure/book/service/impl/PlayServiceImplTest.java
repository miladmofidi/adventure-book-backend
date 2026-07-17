package com.adventure.book.service.impl;

import com.adventure.book.dto.GameStateDTO;
import com.adventure.book.entity.*;
import com.adventure.book.enums.*;
import com.adventure.book.exception.*;
import com.adventure.book.repository.BookRepository;
import com.adventure.book.validation.BookValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PlayServiceImpl")
class PlayServiceImplTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private BookValidator bookValidator;

    @InjectMocks
    private PlayServiceImpl playService;

    private BookEntity validBook;

    @BeforeEach
    void setUp() {
        validBook = buildValidBook();
    }

    @Nested
    @DisplayName("startGame")
    class StartGameTests {

        @Test
        @DisplayName("should return initial game state with BEGIN section and full health")
        void startGame_validBook_returnsGameState() {
            when(bookRepository.findBySlug("demo")).thenReturn(Optional.of(validBook));
            when(bookValidator.validate(validBook)).thenReturn(List.of());

            GameStateDTO result = playService.startGame("demo");

            assertThat(result.sessionId()).isEqualTo(1L);
            assertThat(result.currentSectionNumber()).isEqualTo("1");
            assertThat(result.health()).isEqualTo(10);
            assertThat(result.gameStatus()).isEqualTo(GameStatus.PLAYING);
            assertThat(result.options()).hasSize(2);
        }

        @Test
        @DisplayName("should throw 404 when book does not exist")
        void startGame_bookNotFound_throwsException() {
            when(bookRepository.findBySlug("missing")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> playService.startGame("missing"))
                    .isInstanceOf(BookNotFoundException.class);
        }

        @Test
        @DisplayName("should throw 422 when book is invalid")
        void startGame_invalidBook_throwsException() {
            when(bookRepository.findBySlug("bad")).thenReturn(Optional.of(validBook));
            when(bookValidator.validate(validBook)).thenReturn(List.of("No END section"));

            assertThatThrownBy(() -> playService.startGame("bad"))
                    .isInstanceOf(InvalidBookException.class);
        }

        @Test
        @DisplayName("should assign unique session IDs for multiple games")
        void startGame_multipleSessions_getDifferentIds() {
            when(bookRepository.findBySlug("demo")).thenReturn(Optional.of(validBook));
            when(bookValidator.validate(validBook)).thenReturn(List.of());

            GameStateDTO first = playService.startGame("demo");
            GameStateDTO second = playService.startGame("demo");

            assertThat(first.sessionId()).isNotEqualTo(second.sessionId());
        }
    }

    @Nested
    @DisplayName("makeChoice")
    class MakeChoiceTests {

        @Test
        @DisplayName("should navigate to next section when valid option is chosen")
        void makeChoice_validOption_navigatesToNextSection() {
            when(bookRepository.findBySlug("demo")).thenReturn(Optional.of(validBook));
            when(bookValidator.validate(validBook)).thenReturn(List.of());

            GameStateDTO start = playService.startGame("demo");
            GameStateDTO result = playService.makeChoice("demo", start.sessionId(), 0);

            assertThat(result.currentSectionNumber()).isEqualTo("20");
            assertThat(result.gameStatus()).isEqualTo(GameStatus.PLAYING);
        }

        @Test
        @DisplayName("should return COMPLETED status when reaching an END section")
        void makeChoice_reachEndSection_returnsCompleted() {
            when(bookRepository.findBySlug("demo")).thenReturn(Optional.of(validBook));
            when(bookValidator.validate(validBook)).thenReturn(List.of());

            GameStateDTO start = playService.startGame("demo");
            playService.makeChoice("demo", start.sessionId(), 0);
            GameStateDTO result = playService.makeChoice("demo", start.sessionId(), 0);

            assertThat(result.currentSectionNumber()).isEqualTo("100");
            assertThat(result.gameStatus()).isEqualTo(GameStatus.COMPLETED);
        }

        @Test
        @DisplayName("should reduce health when option has a consequence")
        void makeChoice_withConsequence_reducesHealth() {
            when(bookRepository.findBySlug("demo")).thenReturn(Optional.of(validBook));
            when(bookValidator.validate(validBook)).thenReturn(List.of());

            GameStateDTO start = playService.startGame("demo");
            GameStateDTO result = playService.makeChoice("demo", start.sessionId(), 1);

            assertThat(result.health()).isEqualTo(8);
        }

        @Test
        @DisplayName("should set status to DEAD when health reaches zero")
        void makeChoice_consequenceKillsPlayer_returnsDead() {
            OptionEntity lethalOption = OptionEntity.builder()
                    .description("Die").gotoId("100")
                    .consequence(ConsequenceEntity.builder()
                            .type(ConsequenceType.LOSE_HEALTH).value(10).text("Fatal").build())
                    .build();
            SectionEntity begin = SectionEntity.builder()
                    .sectionNumber(1).text("Begin").type(SectionType.BEGIN)
                    .options(List.of(lethalOption)).build();
            SectionEntity end = SectionEntity.builder()
                    .sectionNumber(100).text("End").type(SectionType.END)
                    .options(List.of()).build();
            BookEntity lethalBook = BookEntity.builder()
                    .id(1L).slug("lethal").title("Lethal").author("A")
                    .difficulty(Difficulty.EASY).categories(Set.of())
                    .sections(List.of(begin, end)).build();

            when(bookRepository.findBySlug("lethal")).thenReturn(Optional.of(lethalBook));
            when(bookValidator.validate(lethalBook)).thenReturn(List.of());

            GameStateDTO start = playService.startGame("lethal");
            GameStateDTO result = playService.makeChoice("lethal", start.sessionId(), 0);

            assertThat(result.health()).isEqualTo(0);
            assertThat(result.playerAlive()).isFalse();
            assertThat(result.gameStatus()).isEqualTo(GameStatus.DEAD);
        }

        @Test
        @DisplayName("should throw error when session does not exist")
        void makeChoice_invalidSession_throwsException() {
            assertThatThrownBy(() -> playService.makeChoice("demo", 999L, 0))
                    .isInstanceOf(InvalidChoiceException.class)
                    .hasMessageContaining("Session not found");
        }

        @Test
        @DisplayName("should throw error when slug does not match session's book")
        void makeChoice_wrongSlug_throwsException() {
            when(bookRepository.findBySlug("demo")).thenReturn(Optional.of(validBook));
            when(bookValidator.validate(validBook)).thenReturn(List.of());

            GameStateDTO start = playService.startGame("demo");

            assertThatThrownBy(() -> playService.makeChoice("other", start.sessionId(), 0))
                    .isInstanceOf(InvalidChoiceException.class)
                    .hasMessageContaining("does not belong");
        }

        @Test
        @DisplayName("should throw error when option index is out of range")
        void makeChoice_invalidOptionIndex_throwsException() {
            when(bookRepository.findBySlug("demo")).thenReturn(Optional.of(validBook));
            when(bookValidator.validate(validBook)).thenReturn(List.of());

            GameStateDTO start = playService.startGame("demo");

            assertThatThrownBy(() -> playService.makeChoice("demo", start.sessionId(), 5))
                    .isInstanceOf(InvalidChoiceException.class)
                    .hasMessageContaining("Invalid option index");
        }
    }

    private BookEntity buildValidBook() {
        ConsequenceEntity consequence = ConsequenceEntity.builder()
                .type(ConsequenceType.LOSE_HEALTH).value(2).text("Cut").build();
        SectionEntity begin = SectionEntity.builder()
                .sectionNumber(1).text("Begin").type(SectionType.BEGIN)
                .options(List.of(
                        OptionEntity.builder().description("Go to 20").gotoId("20").build(),
                        OptionEntity.builder().description("Go to 20 with cut").gotoId("20")
                                .consequence(consequence).build()))
                .build();
        SectionEntity node = SectionEntity.builder()
                .sectionNumber(20).text("Node").type(SectionType.NODE)
                .options(List.of(
                        OptionEntity.builder().description("End").gotoId("100").build()))
                .build();
        SectionEntity end = SectionEntity.builder()
                .sectionNumber(100).text("End").type(SectionType.END)
                .options(List.of()).build();
        return BookEntity.builder()
                .id(1L).slug("demo").title("Demo").author("A")
                .difficulty(Difficulty.EASY).categories(Set.of())
                .sections(List.of(begin, node, end)).build();
    }
}
