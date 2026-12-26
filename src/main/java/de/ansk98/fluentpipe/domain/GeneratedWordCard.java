package de.ansk98.fluentpipe.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Records an AI-generated word card and the word used as its inspiration.
 *
 * @author ansk98
 */
@Entity
@Table(name = "generated_word_card")
public class GeneratedWordCard {

    @Id
    private final UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "inspiration_word_id", nullable = false)
    private Word inspirationWord;

    @OneToOne(optional = false)
    @JoinColumn(name = "word_card_id", nullable = false)
    private WordCard wordCard;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /**
     * JPA no-arg constructor.
     */
    public GeneratedWordCard() {
        this.id = UUID.randomUUID();
    }

    /**
     * Creates a generation record with the current local date and time.
     *
     * @param inspirationWord word used as inspiration
     * @param wordCard        generated word card
     * @return a new generation record
     */
    public static GeneratedWordCard newRecord(Word inspirationWord, WordCard wordCard) {
        GeneratedWordCard record = new GeneratedWordCard();
        record.inspirationWord = inspirationWord;
        record.wordCard = wordCard;
        record.createdAt = LocalDateTime.now();
        return record;
    }

    /**
     * Returns the generation record ID.
     *
     * @return generation record ID
     */
    public UUID getId() {
        return id;
    }

    /**
     * Returns the word used as inspiration.
     *
     * @return inspiration word
     */
    public Word getInspirationWord() {
        return inspirationWord;
    }

    /**
     * Returns the generated word card.
     *
     * @return generated word card
     */
    public WordCard getWordCard() {
        return wordCard;
    }

    /**
     * Returns when the generation record was created.
     *
     * @return creation date and time
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
