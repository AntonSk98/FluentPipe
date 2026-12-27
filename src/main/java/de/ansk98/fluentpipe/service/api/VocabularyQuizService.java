package de.ansk98.fluentpipe.service.api;

import de.ansk98.fluentpipe.domain.QuizMode;
import de.ansk98.fluentpipe.handler.api.callback.InlineCallbackContext;
import de.ansk98.fluentpipe.handler.api.command.Command;

/**
 * Starts and evaluates vocabulary quiz sessions.
 *
 * @author ansk98
 */
public interface VocabularyQuizService {

    /** Prefix used to route Telegram answer buttons. */
    String CALLBACK_PREFIX = "quiz:";

    /**
     * Starts a quiz.
     *
     * @param command initiating command
     * @param mode quiz mode
     */
    void start(Command command, QuizMode mode);

    /**
     * Processes an inline quiz answer.
     *
     * @param context inline callback
     */
    void answer(InlineCallbackContext context);
}
