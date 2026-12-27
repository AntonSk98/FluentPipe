package de.ansk98.fluentpipe.service.impl;

import de.ansk98.fluentpipe.domain.GeneratedWordCard;
import de.ansk98.fluentpipe.domain.Word;
import de.ansk98.fluentpipe.domain.WordCard;
import de.ansk98.fluentpipe.repository.GeneratedWordCardRepository;
import de.ansk98.fluentpipe.repository.WordCardRepository;
import de.ansk98.fluentpipe.repository.WordRepository;
import de.ansk98.fluentpipe.service.api.TelegramClient;
import de.ansk98.fluentpipe.service.api.WordCardService;
import de.ansk98.fluentpipe.service.api.commands.AddWordCommand;
import de.ansk98.fluentpipe.service.api.commands.FetchActiveWordCardCommand;
import de.ansk98.fluentpipe.service.api.commands.SendImagesWithCaptionCommand;
import de.ansk98.fluentpipe.service.api.dto.AnalyzedWordDto;
import de.ansk98.fluentpipe.service.impl.pipe.WordCardImages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Generates and publishes AI word cards using a random existing words as inspiration.
 *
 * @author ansk98
 */
@Service
public class AiWordCardPublisher {

    @Value("${telegram.channel-id}")
    private String groupChannelId;

    static final String AI_OWNER_ID = "ai";

    private final AiWordCardGenerator aiWordCardGenerator;
    private final TelegramClient telegramClient;
    private final WordCardService wordCardService;
    private final WordCardRenderer wordCardRenderer;
    private final WordRepository wordRepository;
    private final WordCardRepository wordCardRepository;
    private final GeneratedWordCardRepository generatedWordCardRepository;
    private static final Logger LOGGER = LoggerFactory.getLogger(AiWordCardPublisher.class);

    /**
     * Constructor.
     *
     * @param aiWordCardGenerator See {@link AiWordCardGenerator}
     * @param telegramClient     See {@link TelegramClient}
     * @param wordCardService    See {@link WordCardService}
     * @param wordCardRenderer   See {@link WordCardRenderer}
     * @param wordRepository     See {@link WordRepository}
     * @param wordCardRepository See {@link WordCardRepository}
     * @param generatedWordCardRepository See {@link GeneratedWordCardRepository}
     */
    public AiWordCardPublisher(AiWordCardGenerator aiWordCardGenerator,
                               TelegramClient telegramClient,
                               WordCardService wordCardService,
                               WordCardRenderer wordCardRenderer,
                               WordRepository wordRepository,
                               WordCardRepository wordCardRepository,
                               GeneratedWordCardRepository generatedWordCardRepository) {
        this.aiWordCardGenerator = aiWordCardGenerator;
        this.telegramClient = telegramClient;
        this.wordCardService = wordCardService;
        this.wordCardRenderer = wordCardRenderer;
        this.wordRepository = wordRepository;
        this.wordCardRepository = wordCardRepository;
        this.generatedWordCardRepository = generatedWordCardRepository;
    }

    /**
     * Generates and publishes a card on the configured schedule. Skips the run if no word
     * is eligible as inspiration.
     */
    @Scheduled(cron = "${fluentpipe.ai-word-card.cron}")
    public void publishAiDrivenWordCard() {
        wordCardService.clearNotPublishedWordCard(AI_OWNER_ID);

        Word inspirationWord = selectInspirationWord();
        if (inspirationWord == null) {
            LOGGER.warn("No unused inspiration word is available for the AI word card.");
            return;
        }

        List<AnalyzedWordDto> toBeAddedWords = aiWordCardGenerator.generateWords(inspirationWord.getWord());
        for (AnalyzedWordDto analyzedWord : toBeAddedWords) {
            wordCardService.addWordToCard(
                    new AddWordCommand(
                            AI_OWNER_ID,
                            analyzedWord.word(),
                            analyzedWord.translation(),
                            analyzedWord.meaning(),
                            analyzedWord.frequency(),
                            analyzedWord.partOfSpeech(),
                            analyzedWord.example(),
                            analyzedWord.exampleTranslation())
            );
        }

        var aiGeneratedWordCard = wordCardService.fetchActiveWordCard(new FetchActiveWordCardCommand(AI_OWNER_ID));

        WordCardImages wordCardImages = wordCardRenderer.renderWordCardAsImages(aiGeneratedWordCard);
        telegramClient.sendImagesWithCaption(new SendImagesWithCaptionCommand(groupChannelId, "#WortschatzDesTages#KI-Edition", wordCardImages.images()));

        WordCard wordCard = wordCardRepository.findByOwnerIdAndPublishedFalse(AI_OWNER_ID)
                .orElseThrow(() -> new IllegalStateException("AI word card was not found after generation"));
        generatedWordCardRepository.save(GeneratedWordCard.newRecord(inspirationWord, wordCard));
        wordCardService.publishWordCard(AI_OWNER_ID);
    }

    private Word selectInspirationWord() {
        Instant cutoff = Instant.now().minus(180, ChronoUnit.DAYS);
        long eligibleWordCount = wordRepository.countEligibleInspirationWords(cutoff);
        if (eligibleWordCount == 0) {
            return null;
        }

        int randomOffset = ThreadLocalRandom.current().nextInt(Math.toIntExact(eligibleWordCount));
        List<Word> eligibleWords = wordRepository.findEligibleInspirationWords(
                        cutoff,
                        PageRequest.of(randomOffset, 1))
                .getContent();
        return eligibleWords.isEmpty() ? null : eligibleWords.getFirst();
    }

}
