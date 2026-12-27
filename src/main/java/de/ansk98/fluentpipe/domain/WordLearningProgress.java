package de.ansk98.fluentpipe.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Persistent learning level for one word, owner and quiz mode.
 *
 * @author ansk98
 */
@Entity
@Table(name = "word_learning_progress",
        uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "word_id", "mode"}))
public class WordLearningProgress {

    /** Inactivity required for each reduction in the learning level. */
    public static final Duration INACTIVITY_PERIOD = Duration.ofDays(30);

    /** Highest learning level. */
    public static final int MAX_LEVEL = 5;

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private String ownerId;

    @Column(name = "word_id", nullable = false)
    private UUID wordId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuizMode mode;

    @Column(nullable = false)
    private int level;

    @Column(name = "last_reviewed_at", nullable = false)
    private Instant lastReviewedAt;

    @Column(name = "inactivity_period_started_at", nullable = false)
    private Instant inactivityPeriodStartedAt;

    @Version
    @Column(nullable = false)
    private long version;

    /** JPA constructor. */
    protected WordLearningProgress() {
    }

    /**
     * Creates progress for an unpractised entry.
     *
     * @param ownerId learner
     * @param wordId word entry
     * @param mode quiz mode
     */
    public WordLearningProgress(String ownerId, UUID wordId, QuizMode mode) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.wordId = wordId;
        this.mode = mode;
        this.lastReviewedAt = Instant.now();
        this.inactivityPeriodStartedAt = lastReviewedAt;
    }

    /** @return the word entry id */
    public UUID getWordId() {
        return wordId;
    }

    /**
     * Returns the stored learning level.
     *
     * @return learning level
     */
    public int getLevel() {
        return level;
    }

    /**
     * Reduces the level for complete inactivity periods not previously applied.
     */
    public void decreaseLevelForInactivity() {
        long periods = Duration.between(inactivityPeriodStartedAt, Instant.now())
                .dividedBy(INACTIVITY_PERIOD);
        if (periods <= 0) {
            return;
        }
        level = (int) Math.max(0, level - periods);
        inactivityPeriodStartedAt = inactivityPeriodStartedAt.plus(INACTIVITY_PERIOD.multipliedBy(periods));
    }

    /**
     * Updates the level based on an answer and resets the inactivity period.
     *
     * @param correct whether the answer was correct
     */
    public void updateLevelAfterAnswer(boolean correct) {
        Instant now = Instant.now();
        level = Math.clamp(level + (correct ? 1 : -2), 0, MAX_LEVEL);
        lastReviewedAt = now;
        inactivityPeriodStartedAt = lastReviewedAt;
    }
}
