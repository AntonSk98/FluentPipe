package de.ansk98.fluentpipe.handler.impl.callback;

import de.ansk98.fluentpipe.handler.api.callback.InlineCallbackContext;
import de.ansk98.fluentpipe.handler.api.callback.InlineCallbackHandler;
import de.ansk98.fluentpipe.service.api.VocabularyQuizService;
import org.springframework.stereotype.Component;

/**
 * Handles quiz answer buttons.
 *
 * @author ansk98
 */
@Component
public class QuizInlineCallbackHandler implements InlineCallbackHandler {

    private final VocabularyQuizService quizService;

    /**
     * Constructor.
     *
     * @param quizService quiz service
     */
    public QuizInlineCallbackHandler(VocabularyQuizService quizService) {
        this.quizService = quizService;
    }

    @Override
    public String supportedCallbackPrefix() {
        return VocabularyQuizService.CALLBACK_PREFIX;
    }

    @Override
    public void handle(InlineCallbackContext context) {
        quizService.answer(context);
    }
}
