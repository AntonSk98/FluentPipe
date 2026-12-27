package de.ansk98.fluentpipe.repository;

import de.ansk98.fluentpipe.domain.QuizMode;
import de.ansk98.fluentpipe.domain.WordLearningProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores learning progress independently for each quiz mode.
 *
 * @author ansk98
 */
public interface WordLearningProgressRepository extends JpaRepository<WordLearningProgress, UUID> {

    /**
     * Finds progress for one card entry and mode.
     *
     * @param ownerId learner
     * @param wordId  word entry
     * @param mode    quiz mode
     * @return matching progress if present
     */
    Optional<WordLearningProgress> findByOwnerIdAndWordIdAndMode(String ownerId, UUID wordId, QuizMode mode);

    /**
     * Finds progress entries that have a level to reduce and are due for an inactivity adjustment.
     *
     * @param level                     exclusive lower bound for the learning level
     * @param inactivityPeriodStartedAt latest start time of an inactivity period eligible for adjustment
     * @return progress entries due for adjustment
     */
    List<WordLearningProgress> findByLevelGreaterThanAndInactivityPeriodStartedAtLessThanEqual(
            int level, Instant inactivityPeriodStartedAt);
}
