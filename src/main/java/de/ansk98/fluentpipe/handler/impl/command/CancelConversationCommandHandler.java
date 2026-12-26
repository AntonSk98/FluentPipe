package de.ansk98.fluentpipe.handler.impl.command;

import de.ansk98.fluentpipe.handler.api.command.Command;
import de.ansk98.fluentpipe.handler.api.command.CommandHandler;
import de.ansk98.fluentpipe.service.api.ConversationContextService;
import de.ansk98.fluentpipe.service.api.TelegramClient;
import de.ansk98.fluentpipe.service.api.commands.SendMessageCommand;
import org.springframework.stereotype.Component;

/**
 * Command to cancel the user's active interaction.
 *
 * @author ansk98
 */
@Component
public class CancelConversationCommandHandler implements CommandHandler {

    private final ConversationContextService conversationContextService;
    private final TelegramClient telegramClient;

    /**
     * Constructor.
     *
     * @param conversationContextService See {@link ConversationContextService}
     * @param telegramClient             See {@link TelegramClient}
     */
    public CancelConversationCommandHandler(ConversationContextService conversationContextService,
                                            TelegramClient telegramClient) {
        this.conversationContextService = conversationContextService;
        this.telegramClient = telegramClient;
    }

    @Override
    public String supportedCommand() {
        return "/cancel";
    }

    @Override
    public void handle(Command command) {
        boolean hadActiveCommand = conversationContextService.hasActiveCommand(command.ownerId());
        conversationContextService.clearCommand(command.ownerId());

        String message = hadActiveCommand
                ? "Die laufende Aktion wurde abgebrochen."
                : "Es gibt keine laufende Aktion.";
        telegramClient.sendMessage(new SendMessageCommand(command.channelId(), message));
    }
}
