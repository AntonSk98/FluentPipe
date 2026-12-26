package de.ansk98.fluentpipe.handler.api.message;

/**
 * Contract for handling an incoming text message that is not part of an active conversation.
 *
 * @author ansk98
 */
public interface TextMessageHandler {

    /**
     * Handles an incoming text message.
     *
     * @param context the message context
     */
    void handle(MessageContext context);
}
