package de.ansk98.fluentpipe.service.impl;

import de.ansk98.fluentpipe.domain.WordLearningProgress;
import de.ansk98.fluentpipe.repository.WordLearningProgressRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Periodically reduces learning levels for words that have not been practised.
 *
 * @author ansk98
 */
@Component
public class WordProgressInactivityAdjustmentJob {

    private static final Logger LOGGER = LoggerFactory.getLogger(WordProgressInactivityAdjustmentJob.class);
    private final WordLearningProgressRepository progressRepository;

    /**
     * Constructor.
     *
     * @param progressRepository learning progress repository
     */
    public WordProgressInactivityAdjustmentJob(WordLearningProgressRepository progressRepository) {
        this.progressRepository = progressRepository;
    }

    /**
     * Applies each completed inactivity period once, including periods missed while offline.
     */
    @Scheduled(cron = "${fluentpipe.word-progress.inactivity-adjustment-cron}", zone = "${fluentpipe.timezone}")
    @Transactional
    public void reduceInactiveLevels() {
        Instant cutoff = Instant.now().minus(WordLearningProgress.INACTIVITY_PERIOD);
        List<WordLearningProgress> inactive = progressRepository
                .findByLevelGreaterThanAndInactivityPeriodStartedAtLessThanEqual(0, cutoff);
        LOGGER.info("Adjusting learning levels for {} inactive entries.", inactive.size());
        inactive.forEach(WordLearningProgress::decreaseLevelForInactivity);
    }
}
