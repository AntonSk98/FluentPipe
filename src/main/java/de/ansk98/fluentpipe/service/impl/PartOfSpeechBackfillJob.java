package de.ansk98.fluentpipe.service.impl;

import de.ansk98.fluentpipe.domain.PartOfSpeech;
import de.ansk98.fluentpipe.domain.Word;
import de.ansk98.fluentpipe.repository.WordRepository;
import de.ansk98.fluentpipe.service.api.AiClient;
import de.ansk98.fluentpipe.service.api.TelegramClient;
import de.ansk98.fluentpipe.service.api.commands.SendMessageCommand;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Temporary backfill for words created before part-of-speech classification.
 *
 * @author ansk98
 * @deprecated Remove after the owner has been notified that the backfill is complete.
 */
@Deprecated
@Component
public class PartOfSpeechBackfillJob {

    private static final int BATCH_SIZE = 5;
    private static final String PROMPT = """
            Classify each German vocabulary entry using its intended meaning and example.
            Choose exactly one category: NOUN, VERB, ADJECTIVE, ADVERB, OTHER.
            Use OTHER for phrases and all other categories. Return exactly one result per input id.
            Respond only with JSON: {"words":[{"id":"input id","partOfSpeech":"NOUN"}]}.
            Entries: ${WORDS}
            """;

    private final WordRepository wordRepository;
    private final AiClient aiClient;
    private final TelegramClient telegramClient;
    private final String ownerId;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private boolean complete;
    private int page;

    /**
     * Constructor.
     *
     * @param wordRepository repository containing words to classify
     * @param aiClient client used to classify words
     * @param telegramClient client used to notify the owner
     * @param ownerId recipient of the completion notification
     */
    public PartOfSpeechBackfillJob(WordRepository wordRepository, AiClient aiClient,
                                   TelegramClient telegramClient, @Value("${telegram.owner-id}") String ownerId) {
        this.wordRepository = wordRepository;
        this.aiClient = aiClient;
        this.telegramClient = telegramClient;
        this.ownerId = ownerId;
    }

    /**
     * Classifies a batch of missing words or notifies the owner when the scan is complete.
     * Failed batches are retried after the remaining batches have been scanned.
     */
    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void backfill() {
        if (complete) {
            return;
        }

        List<Word> words = wordRepository.findByPartOfSpeechIsNullOrderById(PageRequest.of(page, BATCH_SIZE));
        if (words.isEmpty()) {
            if (wordRepository.countByPartOfSpeechIsNull() != 0) {
                page = 0;
                return;
            }
            String counts = Arrays.stream(PartOfSpeech.values())
                    .map(part -> part.name() + " - " + wordRepository.countByPartOfSpeech(part))
                    .collect(Collectors.joining("\n"));
            telegramClient.sendMessage(new SendMessageCommand(ownerId,
                    "Part of speech backfill complete and can be removed.\n" + counts));
            complete = true;
            return;
        }

        try {
            List<InputWord> inputs = words.stream()
                    .map(w -> new InputWord(w.getId(), w.getWord(), w.getTranslation(), w.getMeaning(), w.getExample()))
                    .toList();
            ClassificationResponse response = aiClient.execute(PROMPT,
                    Map.of("WORDS", objectMapper.writeValueAsString(inputs)), ClassificationResponse.class);
            validate(response, words);
            for (Classification result : response.words()) {
                wordRepository.setPartOfSpeechIfMissing(result.id(), result.partOfSpeech());
            }
            page = 0;
        } catch (RuntimeException e) {
            // Move past a failing batch so it cannot block the rest; retry after reaching the end.
            page++;
            throw e;
        }
    }

    private void validate(ClassificationResponse response, List<Word> words) {
        Set<UUID> expectedIds = words.stream().map(Word::getId).collect(Collectors.toSet());
        if (response == null || response.words() == null || response.words().size() != words.size()
                || response.words().stream().anyMatch(result -> result == null || result.id() == null
                || result.partOfSpeech() == null)
                || !response.words().stream().map(Classification::id).collect(Collectors.toSet()).equals(expectedIds)) {
            throw new IllegalStateException("AI returned invalid part-of-speech classifications");
        }
    }

    /**
     * Word and context sent to the AI for classification.
     *
     * @param id word identifier
     * @param word target-language word
     * @param translation native-language translation
     * @param meaning target-language definition
     * @param example usage example
     */
    private record InputWord(UUID id, String word, String translation, String meaning, String example) {
    }

    /**
     * Classification returned for one word.
     *
     * @param id word identifier
     * @param partOfSpeech grammatical category
     */
    public record Classification(UUID id, PartOfSpeech partOfSpeech) {
    }

    /**
     * AI response containing classifications for a batch.
     *
     * @param words classifications for the input words
     */
    public record ClassificationResponse(List<Classification> words) {
    }
}
