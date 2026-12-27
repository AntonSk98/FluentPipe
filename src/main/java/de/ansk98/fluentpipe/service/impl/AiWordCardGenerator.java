package de.ansk98.fluentpipe.service.impl;

import de.ansk98.fluentpipe.config.AiPromptProperties;
import de.ansk98.fluentpipe.service.api.AiClient;
import de.ansk98.fluentpipe.service.api.dto.AnalyzedWordDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Generates and validates the words for an AI word card.
 *
 * @author ansk98
 */
@Service
public class AiWordCardGenerator {

    private final AiPromptProperties aiPromptProperties;
    private final AiClient aiClient;
    private final int wordCount;

    /**
     * Constructor.
     *
     * @param aiPromptProperties See {@link AiPromptProperties}
     * @param aiClient           See {@link AiClient}
     * @param wordCount          number of words to generate per card
     */
    public AiWordCardGenerator(AiPromptProperties aiPromptProperties,
                               AiClient aiClient,
                               @Value("${fluentpipe.ai-word-card.word-count}") int wordCount) {
        if (wordCount <= 0) {
            throw new IllegalArgumentException("AI word card word count must be positive");
        }
        this.aiPromptProperties = aiPromptProperties;
        this.aiClient = aiClient;
        this.wordCount = wordCount;
    }

    /**
     * Generates and analyzes distinct words that do not include the inspiration word.
     * Invalid generated or analyzed words cause the entire attempt to be retried up to two times.
     *
     * @param inspirationWord word used as inspiration
     * @return the analyzed words
     * @throws InvalidGeneratedWordsException if the generated response remains invalid
     */
    @Retryable(includes = InvalidGeneratedWordsException.class, maxRetries = 2)
    public List<AnalyzedWordDto> generateWords(String inspirationWord) {
        List<String> words = generateCandidateWords(inspirationWord);
        List<AnalyzedWordDto> analyzedWords = words.stream()
                .map(this::analyzeWord)
                .toList();
        validateWords(analyzedWords.stream().map(AnalyzedWordDto::word).toList(), inspirationWord);
        return analyzedWords;
    }

    private List<String> generateCandidateWords(String inspirationWord) {
        List<?> generatedWords = aiClient.execute(
                aiPromptProperties.prompts().aiWordCard(),
                Map.of("INSPIRATION_WORD", inspirationWord),
                List.class);

        if (generatedWords == null || generatedWords.size() != wordCount) {
            throw new InvalidGeneratedWordsException("AI must generate exactly " + wordCount + " words");
        }

        if (generatedWords.stream().anyMatch(word -> !(word instanceof String text) || text.isBlank())) {
            throw new InvalidGeneratedWordsException("AI generated an empty or non-string word");
        }
        List<String> words = generatedWords.stream().map(String.class::cast).toList();
        validateWords(words, inspirationWord);
        return words;
    }

    private AnalyzedWordDto analyzeWord(String word) {
        AnalyzedWordDto analyzedWord = aiClient.execute(
                aiPromptProperties.prompts().analyzeWord(),
                Map.of("INPUT_WORD", word),
                AnalyzedWordDto.class);
        if (analyzedWord == null || analyzedWord.word() == null || analyzedWord.word().isBlank()
                || analyzedWord.partOfSpeech() == null) {
            throw new InvalidGeneratedWordsException("AI returned an invalid analyzed word or part of speech");
        }
        return analyzedWord;
    }

    private void validateWords(List<String> words, String inspirationWord) {
        List<String> normalizedWords = words.stream().map(this::normalizeWord).toList();
        if (normalizedWords.contains(normalizeWord(inspirationWord))) {
            throw new InvalidGeneratedWordsException("AI included the inspiration word in the generated card");
        }
        if (normalizedWords.stream().distinct().count() != words.size()) {
            throw new InvalidGeneratedWordsException("AI generated duplicate words");
        }
    }

    private String normalizeWord(String word) {
        return word.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Indicates that the AI response does not satisfy the word-card constraints.
     */
    public static class InvalidGeneratedWordsException extends IllegalStateException {

        InvalidGeneratedWordsException(String message) {
            super(message);
        }
    }
}
