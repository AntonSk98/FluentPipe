package de.ansk98.fluentpipe.repository;

import de.ansk98.fluentpipe.domain.GeneratedWordCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repository interface for managing {@link GeneratedWordCard} entities.
 *
 * @author ansk98
 */
public interface GeneratedWordCardRepository extends JpaRepository<GeneratedWordCard, UUID> {

    /**
     * Finds generation records created at or after the given time.
     *
     * @param createdAt inclusive lower bound for the creation time
     * @return matching generation records
     */
    List<GeneratedWordCard> findByCreatedAtGreaterThanEqual(LocalDateTime createdAt);
}
