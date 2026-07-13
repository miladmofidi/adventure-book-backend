package com.adventure.book.exception;

import java.util.List;

public class InvalidBookException extends RuntimeException {

    private final List<String> validationErrors;

    public InvalidBookException(String bookId, List<String> validationErrors) {
        super("Book '" + bookId + "' failed validation");
        this.validationErrors = validationErrors;
    }

    public List<String> getValidationErrors() {
        return validationErrors;
    }
}
