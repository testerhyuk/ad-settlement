package io.github.hyuk.adsettlement.adevent.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AdConversionRepository extends JpaRepository<AdConversion, UUID> {
    @Modifying
    @Query(value = """
        INSERT INTO ad_conversion (
            conversion_id,
            click_id,
            advertiser_id,
            external_conversion_id,
            occurred_at,
            received_at
        )
        VALUES (
            :conversionId,
            :clickId,
            :advertiserId,
            :externalConversionId,
            :occurredAt,
            :receivedAt
        )
        ON CONFLICT (advertiser_id, external_conversion_id) DO NOTHING
    """, nativeQuery = true)
    int insertIfAbsent(
            @Param("conversionId") UUID conversionId,
            @Param("clickId") UUID clickId,
            @Param("advertiserId") Long advertiserId,
            @Param("externalConversionId") String externalConversionId,
            @Param("occurredAt") Instant occurredAt,
            @Param("receivedAt") Instant receivedAt
    );

    Optional<AdConversion> findByAdvertiserIdAndExternalConversionId(
            Long advertiserId,
            String externalConversionId
    );

    // PURCHASE 5회 제한
    long countByClickId(UUID clickId);
}
