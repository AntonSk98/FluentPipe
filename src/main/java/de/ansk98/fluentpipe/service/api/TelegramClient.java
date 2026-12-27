package de.ansk98.fluentpipe.service.api;

import de.ansk98.fluentpipe.service.api.commands.SendImagesWithCaptionCommand;
import de.ansk98.fluentpipe.service.api.commands.SendMessageCommand;
import de.ansk98.fluentpipe.service.api.commands.SendNewsFeedCommand;
import de.ansk98.fluentpipe.service.api.commands.SendQuizQuestionCommand;
import de.ansk98.fluentpipe.service.api.commands.EditQuizAnswerCommand;

/**
 * Defines a technology-agnostic client abstraction for sending messages,
 * handling updates, and interacting with the Telegram Bot API.
 *
 * @author ansk98
 */
public interface TelegramClient {

    /**
     * Sends a plain message to a user.
     *
     * @param sendMessageCommand command
     */
    void sendMessage(SendMessageCommand sendMessageCommand);

    /**
     * Sends a message to a user with the command's payload serialized as JSON
     * and appended after the message text.
     *
     * @param sendMessageCommand command
     */
    void sendMessageWithJsonPayload(SendMessageCommand sendMessageCommand);

    /**
     * Sends a group of images with a caption (title) to a user.
     *
     * @param sendImagesWithCaptionCommand command
     */
    void sendImagesWithCaption(SendImagesWithCaptionCommand sendImagesWithCaptionCommand);

    /**
     * Command to send news feed to a channel.
     *
     * @param sendNewsFeedCommand command
     */
    void sendNewsFeed(SendNewsFeedCommand sendNewsFeedCommand);

    /**
     * Sends a question with four inline answer buttons.
     *
     * @param command question and its four answer options
     * @throws IllegalStateException if Telegram rejects the request
     */
    void sendQuizQuestion(SendQuizQuestionCommand command);

    /**
     * Acknowledges a quiz answer button press.
     *
     * @param callbackQueryId Telegram callback query id
     * @param message feedback shown to the user
     * @throws IllegalStateException if the message is null or Telegram rejects the request
     */
    void answerQuizCallback(String callbackQueryId, String message);

    /**
     * Edits a quiz question to show the correct answer and removes its inline keyboard.
     *
     * @param command question, correct answer, and optional detail
     * @throws IllegalStateException if Telegram rejects the request
     */
    void editQuizAnswer(EditQuizAnswerCommand command);

    /**
     * Removes the quiz answer buttons from a message.
     *
     * @param channelId chat containing the message
     * @param messageId message id
     */
    void removeQuizKeyboard(String channelId, int messageId);
}