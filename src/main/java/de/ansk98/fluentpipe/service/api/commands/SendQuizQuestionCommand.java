package de.ansk98.fluentpipe.service.api.commands;

/**
 * Command to send a quiz question with four answer options.
 *
 * @param channelId destination chat
 * @param question question prompt
 * @param optionA first answer option
 * @param optionB second answer option
 * @param optionC third answer option
 * @param optionD fourth answer option
 * @author ansk98
 */
public record SendQuizQuestionCommand(String channelId,
                                      String question,
                                      AnswerOption optionA,
                                      AnswerOption optionB,
                                      AnswerOption optionC,
                                      AnswerOption optionD) {

    /**
     * Validates the question and its four options.
     *
     * @throws IllegalStateException if the question or an option is missing
     */
    public SendQuizQuestionCommand {
        if (channelId == null || channelId.isBlank() || question == null || question.isBlank()) {
            throw new IllegalStateException("A quiz question requires a destination and question text");
        }
        if (optionA == null || optionB == null || optionC == null || optionD == null) {
            throw new IllegalStateException("A quiz question requires four answer options");
        }
    }

    /**
     * An answer's displayed text and associated button callback.
     *
     * @param text answer text
     * @param callbackData callback payload
     */
    public record AnswerOption(String text, String callbackData) {

        /**
         * Validates the answer text and callback.
         *
         * @throws IllegalStateException if the text or callback is missing
         */
        public AnswerOption {
            if (text == null || text.isBlank() || callbackData == null || callbackData.isBlank()) {
                throw new IllegalStateException("A quiz answer requires text and a callback");
            }
        }
    }
}
