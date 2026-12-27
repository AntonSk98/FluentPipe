package de.ansk98.fluentpipe.service.api.commands;

import de.ansk98.fluentpipe.domain.QuizMode;

import java.util.UUID;

/**
 * Command to update a learner's progress after a quiz answer.
 *
 * @param ownerId learner
 * @param wordId word entry
 * @param mode quiz mode
 * @param correct whether the answer was correct
 * @author ansk98
 */
public record UpdateLearningProgressCommand(String ownerId,
                                             UUID wordId,
                                             QuizMode mode,
                                             boolean correct) {
}
