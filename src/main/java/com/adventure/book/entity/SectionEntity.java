package com.adventure.book.entity;

import com.adventure.book.enums.SectionType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * A single section in the adventure book's branching narrative.
 * Each section has a type (BEGIN, NODE, or END), narrative text,
 * and zero or more options for the player to choose from.
 * sectionNumber is the logical game ID (used for gotoId navigation).
 */
@Entity
@Table(name = "sections")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SectionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer sectionNumber;

    @Column(columnDefinition = "TEXT")
    private String text;

    @Enumerated(EnumType.STRING)
    @Column(name = "section_type")
    private SectionType type;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, mappedBy = "section", fetch = FetchType.EAGER)
    @Builder.Default
    private List<OptionEntity> options = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id")
    @JsonIgnore
    private BookEntity book;
}
