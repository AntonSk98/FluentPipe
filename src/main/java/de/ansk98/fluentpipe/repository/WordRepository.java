package de.ansk98.fluentpipe.repository;

import de.ansk98.fluentpipe.domain.QuizMode;
import de.ansk98.fluentpipe.domain.PartOfSpeech;
import de.ansk98.fluentpipe.domain.Word;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for managing {@link Word} entities.
 *
 * @author ansk98
 */
public interface WordRepository extends JpaRepository<Word, UUID> {

    String PUBLISHED_QUIZ_WORD_FILTER = """
            where card.published = true
                and w.word is not null and w.translation is not null and w.example is not null
                and trim(w.word) <> '' and trim(w.translation) <> ''
            """;


    String AI_ELIGIBLE_INSPIRATION_FILTER = """
            where card.published = true
            and w.word is not null and trim(w.word) <> ''
            and not exists (
                select g.id
                from GeneratedWordCard g
                where g.createdAt >= :cutoff
                and w.word = g.inspirationWord.word
            )
            """;


    /**
     * Finds a word on any published card.
     *
     * @param wordId word to find
     * @return the word, if it is on a published card
     */
    @Query("""
            select w from WordCard card join card.words w
            where card.published = true and w.id = :wordId
            """)
    Optional<Word> findPublishedQuizWord(@Param("wordId") UUID wordId);

    /**
     * Selects question words with a higher probability for lower learning levels.
     * Dividing a random score by the learning weight favors less-practised words,
     * but does not sample in exact proportion to the weights. Any published card may be used.
     *
     * @param learnerId learner whose progress determines the weight
     * @param mode      quiz mode
     * @param maxLevel  maximum learning level
     * @param pageable  number of words to select
     * @return weighted random question words
     */
    @Query("""
            select w from WordCard card join card.words w
            left join WordLearningProgress p on p.wordId = w.id and p.ownerId = :learnerId and p.mode = :mode
            """ + PUBLISHED_QUIZ_WORD_FILTER + """
            order by abs(cast(function('random') as double))
                / greatest(1, :maxLevel + 1 - coalesce(p.level, 0))
            """)
    List<Word> findWeightedQuizWords(@Param("learnerId") String learnerId, @Param("mode") QuizMode mode,
                                     @Param("maxLevel") int maxLevel, Pageable pageable);

    /**
     * Samples published words as distractors for a question.
     *
     * @param excludedWordId question word to exclude
     * @param partOfSpeech category to prefer
     * @param pageable sample size
     * @return randomly ordered words
     */
    @Query("""
            select w from WordCard card join card.words w
            """ + PUBLISHED_QUIZ_WORD_FILTER + """
            and w.id <> :excludedWordId
            order by case when w.partOfSpeech = :partOfSpeech then 0 else 1 end, function('random')
            """)
    List<Word> findRandomPublishedQuizWords(@Param("excludedWordId") UUID excludedWordId,
                                             @Param("partOfSpeech") PartOfSpeech partOfSpeech, Pageable pageable);

    List<Word> findByPartOfSpeechIsNullOrderById(Pageable pageable);

    long countByPartOfSpeechIsNull();

    long countByPartOfSpeech(PartOfSpeech partOfSpeech);

    @Modifying
    @Transactional
    @Query("update Word w set w.partOfSpeech = :partOfSpeech where w.id = :id and w.partOfSpeech is null")
    int setPartOfSpeechIfMissing(@Param("id") UUID id, @Param("partOfSpeech") PartOfSpeech partOfSpeech);

    /**
     * Finds published-card words whose exact text has not been used as inspiration
     * at or after the cutoff.
     *
     * @param cutoff   inclusive lower bound for recent generation records
     * @param pageable page of eligible words to return
     * @return a page of eligible words
     */
    @Query("select w from WordCard card join card.words w " + AI_ELIGIBLE_INSPIRATION_FILTER)
    Page<Word> findEligibleInspirationWords(
            @Param("cutoff") Instant cutoff,
            Pageable pageable);

    /**
     * Counts published-card words whose text has not been used as inspiration at or after the cutoff,
     * using the same comparison as {@link #findEligibleInspirationWords(Instant, Pageable)}.
     *
     * @param cutoff inclusive lower bound for recent generation records
     * @return number of eligible words
     */
    @Query("select count(w) from WordCard card join card.words w " + AI_ELIGIBLE_INSPIRATION_FILTER)
    long countEligibleInspirationWords(@Param("cutoff") Instant cutoff);
}