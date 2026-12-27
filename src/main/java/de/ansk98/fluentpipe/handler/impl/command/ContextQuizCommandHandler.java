package de.ansk98.fluentpipe.handler.impl.command;

import de.ansk98.fluentpipe.domain.QuizMode;
import de.ansk98.fluentpipe.handler.api.command.Command;
import de.ansk98.fluentpipe.handler.api.command.CommandHandler;
import de.ansk98.fluentpipe.service.api.VocabularyQuizService;
import org.springframework.stereotype.Component;

/**
 * Starts the contextual vocabulary quiz.
 *
 * @author ansk98
 */
@Component
public class ContextQuizCommandHandler implements CommandHandler {

    private final VocabularyQuizService quizService;

    /**
     * Constructor.
     *
     * @param quizService quiz service
     */
    public ContextQuizCommandHandler(VocabularyQuizService quizService) {
        this.quizService = quizService;
    }

    @Override
    public String supportedCommand() {
        return QuizMode.CONTEXT.command();
    }

    @Override
    public void handle(Command command) {
        quizService.start(command, QuizMode.CONTEXT);
    }
}
