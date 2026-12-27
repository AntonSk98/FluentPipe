package de.ansk98.fluentpipe.service.impl;

import de.ansk98.fluentpipe.domain.QuizMode;
import de.ansk98.fluentpipe.service.api.VocabularyQuizService;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Encodes and decodes the data carried by a quiz answer button.
 *
 * @param mode quiz mode
 * @param wordId question word
 * @param correctOption index of the correct answer
 * @param selectedOption index selected by the user
 * @author ansk98
 */
record QuizAnswerCallback(QuizMode mode, UUID wordId, int correctOption, int selectedOption) {

    /**
     * Creates the callback data sent with an answer button.
     *
     * @return encoded callback data
     */
    String toCallbackData() {
        return VocabularyQuizService.CALLBACK_PREFIX + mode.callbackCode() + ":"
                + wordId + ":" + correctOption + ":" + selectedOption;
    }

    /**
     * Checks whether the selected answer is correct.
     *
     * @return true if the selected option is correct
     */
    boolean isCorrect() {
        return correctOption == selectedOption;
    }

    /**
     * Parses callback data without accepting malformed answer indexes or word IDs.
     *
     * @param data callback data from Telegram
     * @return decoded answer, or empty if the data is invalid
     */
    static Optional<QuizAnswerCallback> parse(String data) {
        String[] parts = data.split(":", -1);
        if (parts.length != 5 || !(parts[0] + ":").equals(VocabularyQuizService.CALLBACK_PREFIX)) {
            return Optional.empty();
        }

        Optional<QuizMode> mode = QuizMode.fromCallbackCode(parts[1]);
        boolean validOptions = Stream.of(parts[3], parts[4]).allMatch(option -> option.matches("[0-3]"));
        if (mode.isEmpty() || !validOptions) {
            return Optional.empty();
        }
        try {
            return Optional.of(new QuizAnswerCallback(
                    mode.get(), UUID.fromString(parts[2]), Integer.parseInt(parts[3]), Integer.parseInt(parts[4])));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
