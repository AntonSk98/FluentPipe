package de.ansk98.fluentpipe.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * Direction in which a vocabulary entry is practised.
 *
 * @author ansk98
 */
public enum QuizMode {
    /** German sentence to English translation. */
    CONTEXT("/context", "c"),
    /** English translation to German word. */
    TRANSLATE("/translate", "t");

    /** Telegram command that starts this mode. */
    private final String command;
    /** Compact identifier used in answer callbacks. */
    private final String callbackCode;

    /**
     * Associates a quiz mode with its starting command.
     *
     * @param command starting command
     * @param callbackCode identifier used in answer callbacks
     */
    QuizMode(String command, String callbackCode) {
        this.command = command;
        this.callbackCode = callbackCode;
    }

    /** @return the command used to start this quiz */
    public String command() {
        return command;
    }

    /** @return the identifier used in answer callbacks */
    public String callbackCode() {
        return callbackCode;
    }

    /**
     * Finds the mode represented by an answer callback identifier.
     *
     * @param callbackCode callback identifier
     * @return matching mode, or empty if the identifier is unknown
     */
    public static Optional<QuizMode> fromCallbackCode(String callbackCode) {
        return Arrays.stream(values())
                .filter(mode -> mode.callbackCode.equals(callbackCode))
                .findFirst();
    }
}
