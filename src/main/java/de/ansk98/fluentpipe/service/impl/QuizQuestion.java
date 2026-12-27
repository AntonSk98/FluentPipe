package de.ansk98.fluentpipe.service.impl;

import de.ansk98.fluentpipe.domain.QuizMode;
import de.ansk98.fluentpipe.domain.Word;
import de.ansk98.fluentpipe.service.api.commands.SendQuizQuestionCommand;
import de.ansk98.fluentpipe.service.api.commands.SendQuizQuestionCommand.AnswerOption;

import java.util.List;

/**
 * A quiz question and its shuffled answer options.
 *
 * @param mode quiz mode
 * @param word word being practised
 * @param options displayed answers
 * @param correctOption index of the correct answer
 * @author ansk98
 */
record QuizQuestion(QuizMode mode, Word word, List<String> options, int correctOption) {

    /**
     * Builds the Telegram message and answer buttons for this question.
     *
     * @param channelId destination chat
     * @return command to send the question
     */
    SendQuizQuestionCommand toSendCommand(String channelId) {
        String prompt = mode == QuizMode.CONTEXT
                ? word.getExample() + "\n\nWas bedeutet „" + word.getWord() + "“?"
                : "Welches deutsche Wort bedeutet „" + word.getTranslation() + "“?";
        return new SendQuizQuestionCommand(channelId, prompt,
                answerOption(0), answerOption(1), answerOption(2), answerOption(3));
    }

    /**
     * Creates a button for one answer.
     *
     * @param selectedOption index of the answer
     * @return answer text and callback data
     */
    private AnswerOption answerOption(int selectedOption) {
        QuizAnswerCallback callback = new QuizAnswerCallback(mode, word.getId(), correctOption, selectedOption);
        return new AnswerOption(options.get(selectedOption), callback.toCallbackData());
    }
}
