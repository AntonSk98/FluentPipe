package de.ansk98.fluentpipe.service.api;

import de.ansk98.fluentpipe.service.api.commands.UpdateLearningProgressCommand;

/**
 * Updates persistent vocabulary learning progress.
 *
 * @author ansk98
 */
public interface LearningProgressService {

    /**
     * Updates the learning level for an answer and returns the result.
     *
     * @param command progress update
     * @return updated level
     */
    int updateLevelAfterAnswer(UpdateLearningProgressCommand command);
}
