package com.adventure.book.specification;

import com.adventure.book.entity.BookEntity;
import com.adventure.book.enums.Category;
import com.adventure.book.enums.Difficulty;
import jakarta.persistence.criteria.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import static org.mockito.Mockito.*;

@DisplayName("BookSpecification")
class BookSpecificationTest {

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("should not call any CriteriaBuilder methods when all filters are null")
    void build_noFilters_doesNotCallRootGet() {
        Specification<BookEntity> spec = BookSpecification.build(null, null, null, null);

        Root<BookEntity> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        spec.toPredicate(root, query, cb);

        verify(root, never()).get(anyString());
        verify(cb, never()).like(any(), anyString());
        verify(cb, never()).equal(any(), any());
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("should call like() on title field when title filter is provided")
    void build_titleFilter_callsLikeOnTitle() {
        Specification<BookEntity> spec = BookSpecification.build("adventure", null, null, null);

        Root<BookEntity> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path titlePath = mock(Path.class);

        when(root.get("title")).thenReturn(titlePath);
        when(cb.lower(titlePath)).thenReturn(titlePath);

        spec.toPredicate(root, query, cb);

        verify(root).get("title");
        verify(cb).like(titlePath, "%adventure%");
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("should call equal() on difficulty field when difficulty filter is provided")
    void build_difficultyFilter_callsEqualOnDifficulty() {
        Specification<BookEntity> spec = BookSpecification.build(null, null, null, Difficulty.HARD);

        Root<BookEntity> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path difficultyPath = mock(Path.class);

        when(root.get("difficulty")).thenReturn(difficultyPath);

        spec.toPredicate(root, query, cb);

        verify(cb).equal(difficultyPath, Difficulty.HARD);
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("should skip title filter when title is empty string")
    void build_emptyStringTitle_doesNotCallTitleFilter() {
        Specification<BookEntity> spec = BookSpecification.build("", null, null, null);

        Root<BookEntity> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        spec.toPredicate(root, query, cb);

        verify(root, never()).get("title");
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("should invoke all relevant CriteriaBuilder methods when all filters are provided")
    void build_multipleFilters_callsAllRelevantMethods() {
        Specification<BookEntity> spec = BookSpecification.build("test", "author", Category.FICTION, Difficulty.EASY);

        Root<BookEntity> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path path = mock(Path.class);

        when(root.get(anyString())).thenReturn(path);
        when(cb.lower(any())).thenReturn(path);

        spec.toPredicate(root, query, cb);

        verify(root).get("title");
        verify(root).get("author");
        verify(root).get("difficulty");
        verify(cb).like(any(), contains("test"));
        verify(cb).like(any(), contains("author"));
        verify(cb).equal(path, Difficulty.EASY);
        verify(cb).isMember(Category.FICTION, path);
    }

    private String contains(String value) {
        return argThat(s -> s.toString().contains(value));
    }
}
