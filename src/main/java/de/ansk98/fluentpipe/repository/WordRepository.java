package de.ansk98.fluentpipe.repository;

import de.ansk98.fluentpipe.domain.Word;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Repository interface for managing {@link Word} entities.
 *
 * @author ansk98
 */
public interface WordRepository extends JpaRepository<Word, UUID> {

    String ELIGIBLE_INSPIRATION_FILTER = """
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
     * Finds published-card words whose exact text has not been used as inspiration
     * at or after the cutoff.
     *
     * @param cutoff   inclusive lower bound for recent generation records
     * @param pageable page of eligible words to return
     * @return a page of eligible words
     */
    @Query("select w from WordCard card join card.words w " + ELIGIBLE_INSPIRATION_FILTER)
    Page<Word> findEligibleInspirationWords(
            @Param("cutoff") LocalDateTime cutoff,
            Pageable pageable);

    /**
     * Counts published-card words whose text has not been used as inspiration at or after the cutoff,
     * using the same comparison as {@link #findEligibleInspirationWords(LocalDateTime, Pageable)}.
     *
     * @param cutoff inclusive lower bound for recent generation records
     * @return number of eligible words
     */
    @Query("select count(w) from WordCard card join card.words w " + ELIGIBLE_INSPIRATION_FILTER)
    long countEligibleInspirationWords(@Param("cutoff") LocalDateTime cutoff);
}