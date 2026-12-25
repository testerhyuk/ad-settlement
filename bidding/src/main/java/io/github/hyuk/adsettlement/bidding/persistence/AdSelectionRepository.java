package io.github.hyuk.adsettlement.bidding.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface AdSelectionRepository extends JpaRepository<AdSelection, UUID> {
    @Query("""
    SELECT a.advertisementId
    FROM AdSelection a
    WHERE a.visitorId = :visitorId
        AND a.selectedAt > :since
    GROUP BY a.advertisementId
    HAVING COUNT(a) >= :maxCount
    """)
    List<Long> findFrequencyExceededAdvertisementIds(
            @Param("visitorId") UUID visitorId,
            @Param("since") Instant since,
            @Param("maxCount") long maxCount
    );
}
