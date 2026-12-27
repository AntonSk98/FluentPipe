package de.ansk98.fluentpipe.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Defines commands and their callbacks.
 *
 * @author ansk98
 */
@ConfigurationProperties
public record CommandProperties(List<CommandMapping> commands) {

    /**
     * Finds an optional callback key for the passed command key.
     *
     * @param activeCommand active command key
     * @return callback key, if the command declares one
     */
    public Optional<String> findCallbackFor(String activeCommand) {
        Objects.requireNonNull(activeCommand);

        return commands.stream()
                .filter(command -> activeCommand.equals(command.command()))
                .map(CommandMapping::callback)
                .filter(Objects::nonNull)
                .findFirst();
    }

    /**
     * Represents a single command-to-callback mapping configuration.
     */
    public record CommandMapping(String command, String callback) {
    }
}