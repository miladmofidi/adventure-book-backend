package com.adventure.book.validation;

import com.adventure.book.entity.BookEntity;
import com.adventure.book.entity.SectionEntity;
import com.adventure.book.enums.SectionType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Validates adventure book structure on-demand (not at load time).
 * Checks: single BEGIN section, at least one END, unique section numbers,
 * non-END sections have options, and all gotoId references are valid.
 * Returns a list of error messages (empty = valid).
 */
@Component
public class BookValidator {

    public List<String> validate(BookEntity book) {
        List<String> errors = new ArrayList<>();

        if (book.getSections() == null || book.getSections().isEmpty()) {
            errors.add("Book has no sections");
            return errors;
        }

        validateSingleBegin(book, errors);
        validateHasEnding(book, errors);
        validateUniqueSectionNumbers(book, errors);
        validateNonEndSectionsHaveOptions(book, errors);
        validateSectionRefs(book, errors);

        return errors;
    }

    private void validateSingleBegin(BookEntity book, List<String> errors) {
        long beginCount = book.getSections().stream()
                .filter(s -> s.getType() == SectionType.BEGIN)
                .count();

        if (beginCount == 0) {
            errors.add("Book has no beginning section");
        } else if (beginCount > 1) {
            errors.add("Book has more than one beginning section");
        }
    }

    private void validateHasEnding(BookEntity book, List<String> errors) {
        boolean hasEnd = book.getSections().stream()
                .anyMatch(s -> s.getType() == SectionType.END);

        if (!hasEnd) {
            errors.add("Book has no ending section");
        }
    }

    private void validateUniqueSectionNumbers(BookEntity book, List<String> errors) {
        Set<Integer> seen = new HashSet<>();
        for (SectionEntity section : book.getSections()) {
            if (!seen.add(section.getSectionNumber())) {
                errors.add("Duplicate section number: " + section.getSectionNumber());
            }
        }
    }

    private void validateNonEndSectionsHaveOptions(BookEntity book, List<String> errors) {
        for (SectionEntity section : book.getSections()) {
            if (section.getType() != SectionType.END) {
                if (section.getOptions() == null || section.getOptions().isEmpty()) {
                    errors.add("Section " + section.getSectionNumber() + ": non-ending section must have at least one option");
                }
            }
        }
    }

    private void validateSectionRefs(BookEntity book, List<String> errors) {
        Set<String> sectionNumbers = book.getSections().stream()
                .map(s -> String.valueOf(s.getSectionNumber()))
                .collect(Collectors.toSet());

        for (SectionEntity section : book.getSections()) {
            if (section.getOptions() == null) continue;
            for (var option : section.getOptions()) {
                if (option.getGotoId() != null && !sectionNumbers.contains(option.getGotoId())) {
                    errors.add("Section " + section.getSectionNumber() + ": option references non-existent section " + option.getGotoId());
                }
            }
        }
    }
}
