package io.github.hyuk.adsettlement.adevent.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AdImpressionRepository extends JpaRepository<AdImpression, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO ad_impression (
                impression_id,
                ad_selection_id,
                received_at
            )
            VALUES (
                :impressionId,
                :adSelectionId,
                :receivedAt
            )
            ON CONFLICT (ad_selection_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("impressionId") UUID impressionId,
            @Param("adSelectionId") UUID adSelectionId,
            @Param("receivedAt") Instant receivedAt
    );

    Optional<AdImpression> findByAdSelectionId(UUID adSelectionId);

    Optional<AdImpression> findByImpressionId(UUID impressionId);
}