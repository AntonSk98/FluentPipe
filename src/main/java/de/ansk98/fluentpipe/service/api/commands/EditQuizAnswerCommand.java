package de.ansk98.fluentpipe.service.api.commands;

/**
 * Command to edit a quiz question with its correct answer and optional detail.
 *
 * @param channelId destination chat
 * @param messageId message containing the quiz
 * @param question original quiz prompt
 * @param correctAnswer correct answer
 * @param detail optional example sentence or word meaning
 * @author ansk98
 */
public record EditQuizAnswerCommand(String channelId, int messageId,
                                    String question, String correctAnswer, String detail) {

    /**
     * Validates the command payload.
     *
     * @throws IllegalStateException if required fields are missing
     */
    public EditQuizAnswerCommand {
        if (channelId == null || channelId.isBlank()) {
            throw new IllegalStateException("A quiz edit requires a destination");
        }
        if (question == null || question.isBlank() || correctAnswer == null || correctAnswer.isBlank()) {
            throw new IllegalStateException("A quiz edit requires a question and correct answer");
        }
    }
}
