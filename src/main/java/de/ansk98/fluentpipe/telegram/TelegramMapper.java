package de.ansk98.fluentpipe.telegram;

import de.ansk98.fluentpipe.handler.api.callback.CallbackContext;
import de.ansk98.fluentpipe.handler.api.callback.InlineCallbackContext;
import de.ansk98.fluentpipe.handler.api.command.Command;
import de.ansk98.fluentpipe.handler.api.filter.InteractionContext;
import de.ansk98.fluentpipe.handler.api.message.MessageContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.api.objects.message.MaybeInaccessibleMessage;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static de.ansk98.fluentpipe.handler.api.filter.InteractionContext.EMPTY_CONTEXT;

/**
 * Mapper responsible for converting raw Telegram {@link Update} objects
 * into internal domain models and contexts.
 *
 * @author ansk98
 */
@Component
public class TelegramMapper {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramMapper.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * Extracts the sender of a message or button press to construct an {@link InteractionContext}.
     *
     * @param update the raw incoming Telegram update
     * @return the mapped {@link InteractionContext} containing the user ID and username,
     * or {@link InteractionContext#EMPTY_CONTEXT} if the update contains no sender
     */
    public InteractionContext toInteractionContext(Update update) {
        return findCallbackSender(update)
                .or(() -> findMessageSender(update))
                .map(user -> InteractionContext.of(String.valueOf(user.getId()), user.getUserName()))
                .orElse(EMPTY_CONTEXT);
    }

    /**
     * Maps an inline button press to its sender and message.
     *
     * @param update Telegram callback update
     * @return inline callback context
     */
    public InlineCallbackContext toInlineCallbackContext(Update update) {
        CallbackQuery callback = requireInlineCallback(update);
        MaybeInaccessibleMessage message = requireCallbackMessage(callback);
        User sender = callback.getFrom();
        return new InlineCallbackContext(String.valueOf(sender.getId()),
                String.valueOf(message.getChatId()), message.getMessageId(), callback.getId(), callback.getData());
    }

    /**
     * Extracts and builds a {@link Command} representation from a Telegram update.
     *
     * @param update the raw incoming Telegram update
     * @return the mapped {@link Command}, or {@code null} if no command is present
     */
    public Command toCommand(Update update) {
        return new Command(TelegramUtils.userId(update), TelegramUtils.chatId(update));
    }

    /**
     * Extracts callback metadata from an update to construct a {@link CallbackContext}.
     *
     * @param update the raw incoming Telegram update containing a callback query
     * @return the mapped {@link CallbackContext}, or {@code null} if no callback data is present
     */
    public CallbackContext toCallbackContext(Update update) {
        return Optional.ofNullable(update.getMessage())
                .map(message -> new CallbackContext(TelegramUtils.userId(update), TelegramUtils.chatId(update), message.getText()))
                .orElseThrow(() -> {
                    String payload = OBJECT_MAPPER.writeValueAsString(update);
                    LOGGER.error("Cannot extract callback context from {}", payload);
                    return new IllegalStateException("Cannot extract callback context from " + payload);
                });
    }

    /**
     * Extracts user, chat, and text metadata from an update.
     *
     * @param update the raw Telegram update
     * @return the mapped message context
     */
    public MessageContext toMessageContext(Update update) {
        return Optional.ofNullable(update.getMessage())
                .map(message -> new MessageContext(TelegramUtils.userId(update), TelegramUtils.chatId(update), message.getText()))
                .orElseThrow(() -> new IllegalStateException("Update contains no message"));
    }

    private Optional<User> findCallbackSender(Update update) {
        return Optional.ofNullable(update)
                .map(Update::getCallbackQuery)
                .map(CallbackQuery::getFrom);
    }

    private Optional<User> findMessageSender(Update update) {
        return Optional.ofNullable(update)
                .map(Update::getMessage)
                .map(Message::getFrom);
    }

    private CallbackQuery requireInlineCallback(Update update) {
        CallbackQuery callback = Optional.ofNullable(update)
                .map(Update::getCallbackQuery)
                .orElseThrow(() -> new IllegalStateException("Update contains no inline callback"));
        if (callback.getFrom() == null || callback.getData() == null || callback.getId() == null) {
            throw new IllegalStateException("Inline callback is missing sender, data or callback id");
        }
        return callback;
    }

    private MaybeInaccessibleMessage requireCallbackMessage(CallbackQuery callback) {
        return Optional.ofNullable(callback.getMessage())
                .orElseThrow(() -> new IllegalStateException("Inline callback is missing its message"));
    }
}