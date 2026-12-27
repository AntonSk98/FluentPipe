package de.ansk98.fluentpipe.telegram;

import de.ansk98.fluentpipe.handler.api.callback.CallbackHandler;
import de.ansk98.fluentpipe.handler.api.callback.InlineCallbackHandler;
import de.ansk98.fluentpipe.handler.api.command.CommandHandler;
import de.ansk98.fluentpipe.handler.api.filter.InteractionFilter;
import de.ansk98.fluentpipe.handler.api.message.TextMessageHandler;
import de.ansk98.fluentpipe.service.api.ConversationContextService;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.util.DefaultLongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Core Telegram bot implementation for the FluentPipe framework.
 * Consumes incoming updates, enforces interaction filters, routes commands to their respective handlers,
 * and manages stateful conversation text-to-callback flows.
 *
 * @author ansk98
 */
@Component
class FluentPipeBot extends DefaultLongPollingUpdateConsumer {


    private final TelegramMapper telegramMapper;
    private final Map<String, CommandHandler> commandHandlers;
    private final Map<String, CallbackHandler> callbackHandlers;
    private final Collection<InlineCallbackHandler> inlineCallbackHandlers;
    private final Collection<InteractionFilter> interactionFilters;
    private final ConversationContextService conversationContextService;
    private final TextMessageHandler textMessageHandler;


    /**
     * Constructs a new {@link FluentPipeBot} with the required mappers, services,
     * and registered handlers.
     *
     * @param telegramMapper             mapper for converting raw Telegram updates into domain contexts
     * @param conversationContextService service for tracking active user conversation states
     * @param callbackHandlers           collection of registered callback handlers
     * @param inlineCallbackHandlers     collection of registered inline button handlers
     * @param interactionFilters         collection of filters to evaluate incoming interaction permissions
     * @param commandHandlers            collection of registered command handlers
     * @param textMessageHandler         handler for text messages outside an active conversation
     */
    FluentPipeBot(
            TelegramMapper telegramMapper,
            ConversationContextService conversationContextService,
            Collection<CallbackHandler> callbackHandlers,
            Collection<InlineCallbackHandler> inlineCallbackHandlers,
            Collection<InteractionFilter> interactionFilters,
            Collection<CommandHandler> commandHandlers,
            TextMessageHandler textMessageHandler) {
        this.telegramMapper = telegramMapper;
        this.conversationContextService = conversationContextService;
        this.textMessageHandler = textMessageHandler;
        this.inlineCallbackHandlers = inlineCallbackHandlers;

        this.interactionFilters = interactionFilters;

        this.commandHandlers = commandHandlers
                .stream()
                .collect(Collectors.toMap(CommandHandler::supportedCommand, Function.identity()));

        this.callbackHandlers = callbackHandlers
                .stream()
                .collect(Collectors.toMap(CallbackHandler::supportedCallbackKey, Function.identity()));
    }

    @Override
    public void consume(Update update) {
        var interactionContext = telegramMapper.toInteractionContext(update);

        boolean isFurtherInteractionNotAllowed = interactionFilters
                .stream()
                .noneMatch(interactionFilter -> interactionFilter.isAllowedWithin(interactionContext));

        if (isFurtherInteractionNotAllowed) {
            return;
        }

        if (routeInlineCallback(update)) {
            return;
        }

        if (routeCommand(update)) {
            return;
        }

        if (update == null || !update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        routeText(update);
    }

    private boolean routeInlineCallback(Update update) {
        if (update == null || !update.hasCallbackQuery()) {
            return false;
        }

        var context = telegramMapper.toInlineCallbackContext(update);
        inlineCallbackHandlers.stream()
                .filter(handler -> context.data().startsWith(handler.supportedCallbackPrefix()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unknown inline callback handler"))
                .handle(context);
        return true;
    }

    private boolean routeCommand(Update update) {
        if (!TelegramUtils.isCommand(update)) {
            return false;
        }

        String command = TelegramUtils.extractCommandString(update);
        Optional.ofNullable(commandHandlers.get(command))
                .orElseThrow(() -> new IllegalStateException("Unknown command handler"))
                .handle(telegramMapper.toCommand(update));
        return true;
    }

    private void routeText(Update update) {
        String ownerId = TelegramUtils.userId(update);
        if (conversationContextService.hasActiveCommand(ownerId)) {
            Optional<String> callbackKey = conversationContextService.fetchCallbackForActiveCommand(ownerId);
            if (callbackKey.isPresent()) {
                Optional.ofNullable(callbackHandlers.get(callbackKey.get()))
                        .orElseThrow(() -> new IllegalStateException("Unknown callback handler"))
                        .handle(telegramMapper.toCallbackContext(update));
            } else {
                textMessageHandler.handle(telegramMapper.toMessageContext(update));
            }
            return;
        }

        textMessageHandler.handle(telegramMapper.toMessageContext(update));
    }
}
