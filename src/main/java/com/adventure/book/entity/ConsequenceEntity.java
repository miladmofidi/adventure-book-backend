package com.adventure.book.entity;

import com.adventure.book.enums.ConsequenceType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * An optional effect applied when a player chooses an option.
 * Contains the consequence type (LOSE_HEALTH or GAIN_HEALTH),
 * the value (amount of health change), and a description text.
 * Not every option has a consequence — only risky or rewarding choices.
 */
@Entity
@Table(name = "consequences")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsequenceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "consequence_type")
    private ConsequenceType type;

    @Column(name = "consequence_value")
    private int value;

    @Column(columnDefinition = "TEXT")
    private String text;

    @OneToOne(mappedBy = "consequence")
    @JsonIgnore
    private OptionEntity option;
}
