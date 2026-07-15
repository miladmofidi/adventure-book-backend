package com.adventure.book.specification;

import com.adventure.book.entity.BookEntity;
import com.adventure.book.enums.Category;
import com.adventure.book.enums.Difficulty;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds dynamic JPA Criteria queries for book search. Supports optional
 * filters (title, author, category, difficulty) that are AND-combined.
 * Used with JpaSpecificationExecutor to avoid writing multiple repository
 * query methods for every filter combination.
 */
public class BookSpecification {

    private BookSpecification() {}

    public static Specification<BookEntity> build(String title, String author,
                                                   Category category, Difficulty difficulty) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (title != null && !title.isBlank()) {
                predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("title")),
                        "%" + title.toLowerCase() + "%"));
            }

            if (author != null && !author.isBlank()) {
                predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("author")),
                        "%" + author.toLowerCase() + "%"));
            }

            if (category != null) {
                predicates.add(criteriaBuilder.isMember(category, root.get("categories")));
            }

            if (difficulty != null) {
                predicates.add(criteriaBuilder.equal(root.get("difficulty"), difficulty));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
