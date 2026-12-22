package io.github.hyuk.adsettlement.adevent.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AdHideRepository extends JpaRepository<AdHide, UUID> {
    @Modifying
    @Query(value = """
    INSERT INTO ad_hide(
        hide_id,
        impression_id,
        visitor_id,
        advertiser_id,
        advertisement_id,
        reason,
        received_at
    ) VALUES (
        :hideId,
        :impressionId,
        :visitorId,
        :advertiserId,
        :advertisementId,
        :reason,
        :receivedAt
    )
    ON CONFLICT (impression_id) DO NOTHING
    """, nativeQuery = true)
    int insertIfAbsent(
            @Param("hideId") UUID hideId,
            @Param("impressionId") UUID impressionId,
            @Param("visitorId") UUID visitorId,
            @Param("advertiserId") Long advertiserId,
            @Param("advertisementId") Long advertisementId,
            @Param("reason") String reason,
            @Param("receivedAt") Instant receivedAt
    );

    @Query(value = """
    SELECT DISTINCT h.advertiserId
    FROM AdHide h
    WHERE h.visitorId = :visitorId
        AND h.receivedAt > :since
    """)
    List<Long> findHiddenAdvertiserIds(
            @Param("visitorId") UUID visitorId,
            @Param("since") Instant since
    );
}
