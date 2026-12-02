package io.github.hyuk.adsettlement.adevent.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AdClickRepository extends JpaRepository<AdClick, UUID> {
    Optional<AdClick> findByIdempotencyKey(UUID idempotencyKey);

    @Modifying
    @Query(value = """
        INSERT INTO ad_click(
            click_id,
            impression_id,
            received_at,
            idempotency_key
        )
        VALUES (
                :clickId,
                :impressionId,
                :receivedAt,
                :idempotencyKey
        )
        ON CONFLICT (idempotency_key) DO NOTHING
    """, nativeQuery = true)
    int insertIfAbsent(
            @Param("clickId") UUID clickId,
            @Param("impressionId") UUID impressionId,
            @Param("receivedAt")Instant receivedAt,
            @Param("idempotencyKey") UUID idempotencyKey
    );

}
