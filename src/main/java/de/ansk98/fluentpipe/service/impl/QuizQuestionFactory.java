package de.ansk98.fluentpipe.service.impl;

import de.ansk98.fluentpipe.domain.QuizMode;
import de.ansk98.fluentpipe.domain.Word;
import de.ansk98.fluentpipe.domain.WordLearningProgress;
import de.ansk98.fluentpipe.repository.WordRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Creates quiz questions from published words, weighted by learning progress.
 *
 * @author ansk98
 */
@Component
class QuizQuestionFactory {

    private static final int OPTION_COUNT = 4;
    private final WordRepository wordRepository;

    /**
     * Creates a question factory.
     *
     * @param wordRepository published vocabulary repository
     */
    QuizQuestionFactory(WordRepository wordRepository) {
        this.wordRepository = wordRepository;
    }

    /**
     * Creates a question when enough words exist.
     *
     * @param ownerId learner
     * @param mode quiz mode
     * @return a question, or empty when the quiz cannot continue
     */
    Optional<QuizQuestion> create(String ownerId, QuizMode mode) {
        List<Word> selectedWords = wordRepository.findWeightedQuizWords(
                ownerId, mode, WordLearningProgress.MAX_LEVEL, PageRequest.of(0, 1));
        if (selectedWords.isEmpty()) {
            return Optional.empty();
        }

        Word selectedWord = selectedWords.getFirst();
        List<Word> distractors = wordRepository.findRandomPublishedQuizWords(
                selectedWord.getId(), selectedWord.getPartOfSpeech(), PageRequest.of(0, OPTION_COUNT - 1));
        if (distractors.size() < OPTION_COUNT - 1) {
            return Optional.empty();
        }
        String correctAnswer = answerFor(selectedWord, mode).trim();
        List<String> options = new ArrayList<>(distractors.stream()
                .map(word -> answerFor(word, mode).trim())
                .toList());
        options.add(correctAnswer);
        Collections.shuffle(options);
        return Optional.of(new QuizQuestion(mode, selectedWord, options, options.indexOf(correctAnswer)));
    }

    /**
     * Returns the answer for a word in the chosen quiz direction.
     *
     * @param word quiz word
     * @param mode quiz mode
     * @return answer text
     */
    private static String answerFor(Word word, QuizMode mode) {
        return mode == QuizMode.CONTEXT ? word.getTranslation() : word.getWord();
    }

}
