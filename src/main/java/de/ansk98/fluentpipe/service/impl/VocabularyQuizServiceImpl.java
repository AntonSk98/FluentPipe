package de.ansk98.fluentpipe.service.impl;

import de.ansk98.fluentpipe.domain.QuizMode;
import de.ansk98.fluentpipe.domain.Word;
import de.ansk98.fluentpipe.domain.WordLearningProgress;
import de.ansk98.fluentpipe.handler.api.callback.InlineCallbackContext;
import de.ansk98.fluentpipe.handler.api.command.Command;
import de.ansk98.fluentpipe.repository.WordRepository;
import de.ansk98.fluentpipe.service.api.ConversationContextService;
import de.ansk98.fluentpipe.service.api.LearningProgressService;
import de.ansk98.fluentpipe.service.api.TelegramClient;
import de.ansk98.fluentpipe.service.api.VocabularyQuizService;
import de.ansk98.fluentpipe.service.api.commands.EditQuizAnswerCommand;
import de.ansk98.fluentpipe.service.api.commands.SendMessageCommand;
import de.ansk98.fluentpipe.service.api.commands.UpdateLearningProgressCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Coordinates vocabulary quiz sessions and answer processing.
 *
 * @author ansk98
 */
@Service
public class VocabularyQuizServiceImpl implements VocabularyQuizService {

    private static final Logger LOGGER = LoggerFactory.getLogger(VocabularyQuizServiceImpl.class);
    private final WordRepository wordRepository;
    private final QuizQuestionFactory questionFactory;
    private final LearningProgressService learningProgressService;
    private final ConversationContextService conversationContextService;
    private final TelegramClient telegramClient;

    /**
     * Constructor.
     *
     * @param wordRepository published vocabulary repository
     * @param questionFactory quiz question factory
     * @param learningProgressService learning progress service
     * @param conversationContextService active conversation service
     * @param telegramClient Telegram client
     */
    public VocabularyQuizServiceImpl(WordRepository wordRepository,
                                     QuizQuestionFactory questionFactory,
                                     LearningProgressService learningProgressService,
                                     ConversationContextService conversationContextService,
                                     TelegramClient telegramClient) {
        this.wordRepository = wordRepository;
        this.questionFactory = questionFactory;
        this.learningProgressService = learningProgressService;
        this.conversationContextService = conversationContextService;
        this.telegramClient = telegramClient;
    }

    /**
     * Starts a quiz if enough published words are available.
     *
     * @param command initiating command
     * @param mode quiz mode
     */
    @Override
    public synchronized void start(Command command, QuizMode mode) {
        Optional<QuizQuestion> question = questionFactory.create(command.ownerId(), mode);
        if (question.isEmpty()) {
            telegramClient.sendMessage(new SendMessageCommand(command.channelId(),
                    "Du brauchst mindestens vier Wörter mit Beispielsatz auf veröffentlichten Wortkarten."));
            return;
        }
        conversationContextService.startCommand(command.ownerId(), mode.command());
        sendQuestion(command.ownerId(), command.channelId(), question.get());
    }

    /**
     * Evaluates a Telegram button press and continues the active quiz.
     *
     * @param context inline callback
     */
    @Override
    public synchronized void answer(InlineCallbackContext context) {
        Optional<QuizAnswerCallback> parsedAnswer = QuizAnswerCallback.parse(context.data());
        if (parsedAnswer.isEmpty()) {
            telegramClient.answerQuizCallback(context.callbackQueryId(), "Ungültige Antwort.");
            return;
        }
        QuizAnswerCallback answer = parsedAnswer.get();
        Optional<String> activeCommand = conversationContextService.fetchActiveCommand(context.ownerId());
        if (activeCommand.isEmpty() || !activeCommand.get().equals(answer.mode().command())) {
            telegramClient.answerQuizCallback(context.callbackQueryId(), "Dieses Quiz ist nicht mehr aktiv.");
            return;
        }

        Optional<Word> word = wordRepository.findPublishedQuizWord(answer.wordId());
        if (word.isEmpty()) {
            telegramClient.answerQuizCallback(context.callbackQueryId(), "Dieses Wort ist nicht mehr verfügbar.");
            return;
        }
        acknowledgeAnswer(context, answer, word.get());
        continueQuiz(context, answer);
    }

    /**
     * Updates learning progress, acknowledges the answer, and edits the question when possible.
     *
     * @param context inline callback
     * @param answer decoded answer
     * @param word answered word
     */
    private void acknowledgeAnswer(InlineCallbackContext context, QuizAnswerCallback answer, Word word) {
        int level = learningProgressService.updateLevelAfterAnswer(
                new UpdateLearningProgressCommand(context.ownerId(), answer.wordId(), answer.mode(), answer.isCorrect()));
        String solution = answer.mode() == QuizMode.CONTEXT ? word.getTranslation() : word.getWord();
        String feedback = (answer.isCorrect()
                ? "🎉 Richtig!"
                : "💡 Leider falsch. Richtig: " + solution)
                + " Lernstand: " + level + "/" + WordLearningProgress.MAX_LEVEL;
        telegramClient.answerQuizCallback(context.callbackQueryId(), feedback);
        try {
            String question = answer.mode() == QuizMode.CONTEXT
                    ? word.getExample() + "\n\nWas bedeutet „" + word.getWord() + "“?"
                    : "Welches deutsche Wort bedeutet „" + word.getTranslation() + "“?";
            telegramClient.editQuizAnswer(new EditQuizAnswerCommand(
                    context.channelId(), context.messageId(), question, solution,
                    answer.mode() == QuizMode.TRANSLATE ? word.getExample() : word.getMeaning()));
        } catch (IllegalStateException e) {
            LOGGER.warn("Could not edit answered quiz message {}", context.messageId(), e);
        }
    }

    /**
     * Sends the next question or ends the quiz if none can be created.
     *
     * @param context inline callback
     * @param answer decoded answer
     */
    private void continueQuiz(InlineCallbackContext context, QuizAnswerCallback answer) {
        Optional<QuizQuestion> nextQuestion = questionFactory.create(context.ownerId(), answer.mode());
        if (nextQuestion.isEmpty()) {
            conversationContextService.clearCommand(context.ownerId());
            telegramClient.sendMessage(new SendMessageCommand(context.channelId(),
                    "Das Quiz wurde beendet, weil nicht mehr genug Wörter mit Beispielsatz verfügbar sind."));
            return;
        }
        conversationContextService.startCommand(context.ownerId(), answer.mode().command());
        sendQuestion(context.ownerId(), context.channelId(), nextQuestion.get());
    }

    /**
     * Sends a question, clearing the active quiz if sending fails.
     *
     * @param ownerId learner
     * @param channelId destination chat
     * @param question question to send
     */
    private void sendQuestion(String ownerId, String channelId, QuizQuestion question) {
        try {
            telegramClient.sendQuizQuestion(question.toSendCommand(channelId));
        } catch (IllegalStateException e) {
            conversationContextService.clearCommand(ownerId);
            throw e;
        }
    }
}
