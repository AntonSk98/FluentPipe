package de.ansk98.fluentpipe.handler.impl.message;

import de.ansk98.fluentpipe.config.AiPromptProperties;
import de.ansk98.fluentpipe.handler.api.message.MessageContext;
import de.ansk98.fluentpipe.handler.api.message.TextMessageHandler;
import de.ansk98.fluentpipe.service.api.AiClient;
import de.ansk98.fluentpipe.service.api.TelegramClient;
import de.ansk98.fluentpipe.service.api.WordCardService;
import de.ansk98.fluentpipe.service.api.commands.AddWordCommand;
import de.ansk98.fluentpipe.service.api.commands.SendMessageCommand;
import de.ansk98.fluentpipe.service.api.dto.AnalyzedWordDto;
import de.ansk98.fluentpipe.service.api.dto.WordDto;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Analyzes a text message and adds it to the active word card.
 *
 * @author ansk98
 */
@Component
public class OnWordProvidedMessageHandler implements TextMessageHandler {

    private final WordCardService wordCardService;
    private final AiClient aiClient;
    private final AiPromptProperties aiPromptProperties;
    private final TelegramClient telegramClient;

    /**
     * Constructor.
     *
     * @param wordCardService     See {@link WordCardService}
     * @param aiClient            See {@link AiClient}
     * @param aiPromptProperties See {@link AiPromptProperties}
     * @param telegramClient     See {@link TelegramClient}
     */
    public OnWordProvidedMessageHandler(WordCardService wordCardService,
                                        AiClient aiClient,
                                        AiPromptProperties aiPromptProperties,
                                        TelegramClient telegramClient) {
        this.wordCardService = wordCardService;
        this.aiClient = aiClient;
        this.aiPromptProperties = aiPromptProperties;
        this.telegramClient = telegramClient;
    }

    @Override
    public void handle(MessageContext context) {
        AnalyzedWordDto analyzedWord = aiClient.execute(
                aiPromptProperties.prompts().analyzeWord(),
                Map.of("INPUT_WORD", context.text()),
                AnalyzedWordDto.class);

        AddWordCommand addWordCommand = new AddWordCommand(
                context.ownerId(),
                analyzedWord.word(),
                analyzedWord.translation(),
                analyzedWord.meaning(),
                analyzedWord.frequency(),
                analyzedWord.partOfSpeech(),
                analyzedWord.example(),
                analyzedWord.exampleTranslation());

        WordDto addedWord = wordCardService.addWordToCard(addWordCommand);

        telegramClient.sendMessageWithJsonPayload(new SendMessageCommand(context.channelId(), "Zack, im Wortschatz gelandet! ⚡", addedWord));
    }
}
