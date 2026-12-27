package de.ansk98.fluentpipe.service.impl;

import de.ansk98.fluentpipe.domain.WordLearningProgress;
import de.ansk98.fluentpipe.repository.WordLearningProgressRepository;
import de.ansk98.fluentpipe.service.api.LearningProgressService;
import de.ansk98.fluentpipe.service.api.commands.UpdateLearningProgressCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation of {@link LearningProgressService}.
 *
 * @author ansk98
 */
@Service
public class LearningProgressServiceImpl implements LearningProgressService {

    private final WordLearningProgressRepository wordLearningProgressRepository;

    /**
     * Constructor.
     *
     * @param wordLearningProgressRepository learning progress repository
     */
    public LearningProgressServiceImpl(WordLearningProgressRepository wordLearningProgressRepository) {
        this.wordLearningProgressRepository = wordLearningProgressRepository;
    }

    /**
     * Updates the learning level for an answer and returns the result.
     *
     * @param command progress update
     * @return updated level
     */
    @Transactional
    @Override
    public int updateLevelAfterAnswer(UpdateLearningProgressCommand command) {
        WordLearningProgress progress = wordLearningProgressRepository.findByOwnerIdAndWordIdAndMode(
                        command.ownerId(), command.wordId(), command.mode())
                .orElseGet(() -> new WordLearningProgress(
                        command.ownerId(), command.wordId(), command.mode()));
        progress.updateLevelAfterAnswer(command.correct());
        wordLearningProgressRepository.save(progress);
        return progress.getLevel();
    }
}
