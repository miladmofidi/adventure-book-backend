package com.adventure.book.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    @InjectMocks
    private GlobalExceptionHandler handler;

    private HttpServletRequest mockRequest(String path) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(path);
        return request;
    }

    @Test
    @DisplayName("should return 404 when book is not found")
    void handleBookNotFound_returns404() {
        BookNotFoundException ex = new BookNotFoundException("demo");
        ResponseEntity<Map<String, Object>> response = handler.handleBookNotFound(ex, mockRequest("/api/books/demo"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("status", 404);
        assertThat(response.getBody().get("message").toString()).contains("demo");
    }

    @Test
    @DisplayName("should return 422 with validation errors for invalid book")
    void handleInvalidBook_returns422WithErrors() {
        InvalidBookException ex = new InvalidBookException("demo", List.of("No END section", "Missing option"));
        ResponseEntity<Map<String, Object>> response = handler.handleInvalidBook(ex, mockRequest("/api/play/demo/start"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).containsEntry("status", 422);
        assertThat(response.getBody()).containsKey("validationErrors");
        @SuppressWarnings("unchecked")
        List<String> errors = (List<String>) response.getBody().get("validationErrors");
        assertThat(errors).hasSize(2);
    }

    @Test
    @DisplayName("should return 400 for invalid choice")
    void handleInvalidChoice_returns400() {
        InvalidChoiceException ex = new InvalidChoiceException("Bad index");
        ResponseEntity<Map<String, Object>> response = handler.handleInvalidChoice(ex, mockRequest("/api/play/demo/choose"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("status", 400);
    }

    @Test
    @DisplayName("should return 409 when game is over")
    void handleGameOver_returns409() {
        GameOverException ex = new GameOverException("Player is dead");
        ResponseEntity<Map<String, Object>> response = handler.handleGameOver(ex, mockRequest("/api/play/demo/choose"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).containsEntry("status", 409);
    }

    @Test
    @DisplayName("should return 404 when section is not found")
    void handleSectionNotFound_returns404() {
        SectionNotFoundException ex = new SectionNotFoundException("999");
        ResponseEntity<Map<String, Object>> response = handler.handleSectionNotFound(ex, mockRequest("/api/play/demo/choose"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("status", 404);
    }

    @Test
    @DisplayName("should return 500 for unexpected exceptions")
    void handleGeneral_returns500() {
        Exception ex = new RuntimeException("Something broke");
        ResponseEntity<Map<String, Object>> response = handler.handleGeneral(ex, mockRequest("/api/unknown"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).containsEntry("status", 500);
    }

    @Test
    @DisplayName("should include timestamp and path in all error responses")
    void allResponses_containTimestampAndPath() {
        BookNotFoundException ex = new BookNotFoundException("test");
        ResponseEntity<Map<String, Object>> response = handler.handleBookNotFound(ex, mockRequest("/api/test"));

        assertThat(response.getBody()).containsKey("timestamp");
        assertThat(response.getBody()).containsEntry("path", "/api/test");
    }
}
