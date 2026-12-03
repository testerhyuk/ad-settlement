package io.github.hyuk.adsettlement.bidding.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AdSelectionRepository extends JpaRepository<AdSelection, UUID> {
    @Query(value = """
        SELECT landing_url
        FROM ad_selection
        WHERE ad_selection_id = :adSelectionId
    """, nativeQuery = true)
    String getLandingUrl(@Param("adSelectionId") UUID adSelectionId);
}
