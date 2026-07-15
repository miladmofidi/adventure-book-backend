package com.adventure.book.loader;

import com.adventure.book.dto.json.*;
import com.adventure.book.entity.*;
import com.adventure.book.enums.Category;
import com.adventure.book.enums.ConsequenceType;
import com.adventure.book.enums.Difficulty;
import com.adventure.book.enums.SectionType;
import com.adventure.book.repository.BookRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Loads adventure book data from JSON files in classpath:books/ at startup.
 * Implements CommandLineRunner to auto-execute after Spring context init.
 * Uses intermediate POJO records for JSON deserialization, then maps to
 * JPA entities. Logs a summary of loaded/failed books.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookDataLoader implements CommandLineRunner {

    private final BookRepository bookRepository;
    private final ObjectMapper objectMapper;

    @Override
    public void run(String... args) throws Exception {
        Resource[] resources = new PathMatchingResourcePatternResolver()
                .getResources("classpath:books/*.json");

        log.info("=== Book Data Loader ===");
        log.info("Found {} JSON file(s) in classpath:books/", resources.length);

        int loaded = 0;
        int failed = 0;
        for (Resource resource : resources) {
            String slug = resource.getFilename().replace(".json", "");
            try {
                BookRecord json = objectMapper.readValue(resource.getInputStream(), BookRecord.class);
                bookRepository.save(toEntity(json, slug));
                loaded++;
                log.info("  [OK]    {} — '{}'", slug, json.title());
            } catch (Exception e) {
                failed++;
                log.warn("  [SKIP]  {} — {}", slug, e.getMessage());
            }
        }

        log.info("=== Summary: {} loaded, {} failed, {} total ===", loaded, failed, resources.length);
    }

    private BookEntity toEntity(BookRecord json, String slug) {
        BookEntity book = BookEntity.builder()
                .slug(slug)
                .title(json.title() != null ? json.title() : slug)
                .author(json.author() != null ? json.author() : "Unknown")
                .difficulty(parseEnum(json.difficulty(), Difficulty.class, Difficulty.EASY))
                .categories(parseCategories(json.categories()))
                .build();
        book.setSections(toSections(json.sections(), book));
        return book;
    }

    private List<SectionEntity> toSections(List<SectionRecord> jsonSections, BookEntity book) {
        if (jsonSections == null) return List.of();
        return jsonSections.stream()
                .map(s -> toEntity(s, book))
                .collect(Collectors.toList());
    }

    private SectionEntity toEntity(SectionRecord json, BookEntity book) {
        SectionEntity section = SectionEntity.builder()
                .sectionNumber(json.sectionNumber())
                .text(json.text() != null ? json.text() : "")
                .type(parseEnum(json.type(), SectionType.class, SectionType.NODE))
                .book(book)
                .build();
        section.setOptions(toOptions(json.options(), section));
        return section;
    }

    private List<OptionEntity> toOptions(List<OptionRecord> jsonOptions, SectionEntity section) {
        if (jsonOptions == null) return List.of();
        return jsonOptions.stream()
                .map(o -> toEntity(o, section))
                .collect(Collectors.toList());
    }

    private OptionEntity toEntity(OptionRecord json, SectionEntity section) {
        OptionEntity option = OptionEntity.builder()
                .description(json.description() != null ? json.description() : "")
                .gotoId(json.gotoId() != null ? json.gotoId() : "")
                .section(section)
                .build();

        if (json.consequence() != null) {
            option.setConsequence(toEntity(json.consequence()));
        }

        return option;
    }

    private ConsequenceEntity toEntity(ConsequenceRecord json) {
        return ConsequenceEntity.builder()
                .type(parseEnum(json.type(), ConsequenceType.class, ConsequenceType.LOSE_HEALTH))
                .value(json.value())
                .text(json.text() != null ? json.text() : "")
                .build();
    }

    private Set<Category> parseCategories(List<String> categories) {
        if (categories == null) return Set.of();
        return categories.stream()
                .map(c -> parseEnum(c, Category.class, null))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private <T extends Enum<T>> T parseEnum(String value, Class<T> type, T defaultValue) {
        if (value == null || value.isBlank()) return defaultValue;
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return defaultValue;
        }
    }
}
