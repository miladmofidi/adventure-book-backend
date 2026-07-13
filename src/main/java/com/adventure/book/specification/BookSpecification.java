package com.adventure.book.specification;

import com.adventure.book.entity.BookEntity;
import com.adventure.book.enums.Category;
import com.adventure.book.enums.Difficulty;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class BookSpecification {

    private BookSpecification() {}

    public static Specification<BookEntity> build(String title, String author,
                                                   Category category, Difficulty difficulty) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (title != null && !title.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")),
                        "%" + title.toLowerCase() + "%"));
            }

            if (author != null && !author.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("author")),
                        "%" + author.toLowerCase() + "%"));
            }

            if (category != null) {
                predicates.add(cb.isMember(category, root.get("categories")));
            }

            if (difficulty != null) {
                predicates.add(cb.equal(root.get("difficulty"), difficulty));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
