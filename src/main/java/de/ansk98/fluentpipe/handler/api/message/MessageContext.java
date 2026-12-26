package de.ansk98.fluentpipe.handler.api.message;

/**
 * Represents an incoming text message from a user.
 *
 * @param ownerId   owner id
 * @param channelId channel id
 * @param text      message text
 * @author ansk98
 */
public record MessageContext(String ownerId, String channelId, String text) {
}
