package de.ansk98.fluentpipe.repository;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import de.ansk98.fluentpipe.domain.ConversationState;
import org.springframework.stereotype.Repository;

import java.time.Duration;

/**
 * In-memory cache to keep track of ongoing commands for users.
 * Some commands require interaction with a user—for example, adding a new word requires first prompting the user to provide it.
 * Active commands expire after one minute so abandoned interactions do not linger.
 *
 * @author ansk98
 */
@Repository
public class ConversationStateStore {

    private final Cache<String, String> activeCommands = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(5))
            .build();

    /**
     * Marks a command as ongoing.
     *
     * @param conversationState conversation state
     */
    public void markAsOngoingCommand(ConversationState conversationState) {
        activeCommands.put(conversationState.ownerId(), conversationState.command());
    }

    /**
     * Helpful method to check if there is an active command for a user.
     *
     * @param ownerId owner id
     * @return true if there exists an ongoing command
     */
    public boolean hasActiveCommand(String ownerId) {
        return activeCommands.getIfPresent(ownerId) != null;
    }

    /**
     * Returns the active command for a user.
     *
     * @param ownerId owner id
     * @return active command
     * @throws IllegalStateException if there is no active command for a given user
     */
    public String requireActiveCommand(String ownerId) {
        String activeCommand = activeCommands.getIfPresent(ownerId);
        if (activeCommand != null) {
            return activeCommand;
        }

        throw new IllegalStateException("No active command for a user " + ownerId);
    }

    /**
     * Marks a command as finished.
     *
     * @param ownerId owner id
     */
    public void finishCommand(String ownerId) {
        activeCommands.invalidate(ownerId);
    }
}
