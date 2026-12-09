package io.github.hyuk.adsettlement.billing.persistence;

import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface CpaReservationRepository extends JpaRepository<CpaReservation, UUID> {
    Optional<CpaReservation> findByImpressionId(UUID impressionId);

    // 전환 과금용 조회
    // - 같은 노출의 전환이 동시에 들어와도 한 건씩 처리되도록 예약 행에 쓰기 락을 건다
    // - 락은 트랜잭션이 끝날 때까지 유지된다
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM CpaReservation r
        WHERE r.impressionId = :impressionId
    """)
    Optional<CpaReservation> findByImpressionIdForUpdate(@Param("impressionId") UUID impressionId);

    @Modifying
    @Query("""
        UPDATE CpaReservation r
        SET r.status = :status, r.updatedAt = :updatedAt
        WHERE r.reservationId = :reservationId
    """)
    int updateStatus(
            @Param("reservationId") UUID reservationId,
            @Param("status") ReservationStatus status,
            @Param("updatedAt") Instant updatedAt
    );
}
