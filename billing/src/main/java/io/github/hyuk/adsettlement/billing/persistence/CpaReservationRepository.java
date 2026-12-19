package io.github.hyuk.adsettlement.billing.persistence;

import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import io.github.hyuk.adsettlement.billing.persistence.projection.ExpiredReservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CpaReservationRepository extends JpaRepository<CpaReservation, UUID> {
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

    // 환불 배치 대상 조회 (no-offset)
    // - 만료 시각이 requestTime 이전인 RESERVED 예약을 reservation_id 순으로 limit 건씩 읽는다
    // - 이전 조회의 마지막 reservation_id보다 큰 것부터 읽어서, 앞의 건이 REFUNDED로 바뀌어 조건에서 빠져도 누락이 없다
    // - 첫 조회는 lastReservationId에 가장 작은 UUID를 넣는다
    @Query("""
        SELECT new io.github.hyuk.adsettlement.billing.persistence.projection.ExpiredReservation(
            r.reservationId,
            r.advertisementId,
            r.reservationAmount
        )
        FROM CpaReservation r
        WHERE r.status = io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus.RESERVED
          AND r.expiresAt < :requestTime
          AND r.reservationId > :lastReservationId
          AND r.refundFailedAt IS NULL
        ORDER BY r.reservationId
    """)
    List<ExpiredReservation> findExpiredReservations(
            @Param("requestTime") Instant requestTime,
            @Param("lastReservationId") UUID lastReservationId,
            Limit limit
    );

    // 환불 배치용 조건부 상태 변경 (RESERVED -> REFUNDED)
    // - 현재 상태가 RESERVED일 때만 바꾼다. 조회 후 그 사이 전환으로 CONFIRMED가 됐거나, 다른 실행이 이미 환불했으면 0을 반환한다
    // - 반환값이 1일 때만 예산을 복구해야 한다
    @Modifying
    @Query("""
        UPDATE CpaReservation r
        SET r.status = io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus.REFUNDED,
            r.updatedAt = :updatedAt
        WHERE r.reservationId = :reservationId
          AND r.status = io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus.RESERVED
    """)
    int refundIfReserved(
            @Param("reservationId") UUID reservationId,
            @Param("updatedAt") Instant updatedAt
    );

    // 환불 실패 기록용 조회
    // - 아직 RESERVED이고 배치에서 빠지지 않은 예약만 찾는다
    // - 그 사이 전환으로 CONFIRMED가 됐으면 비어 있다 → 기록할 필요 없음
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM CpaReservation r
        WHERE r.reservationId = :reservationId
          AND r.status =
              io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus.RESERVED
          AND r.refundFailedAt IS NULL
    """)
    Optional<CpaReservation> findRefundTargetForUpdate(
            @Param("reservationId") UUID reservationId
    );

    // 환불 실패 기록
    // - 실패 횟수 +1
    // - 최대 횟수에 닿았으면 refundFailedAt에 시각을, 아니면 null을 넣는다
    @Modifying
    @Query("""
        UPDATE CpaReservation r
        SET r.refundAttemptCount = r.refundAttemptCount + 1,
            r.refundFailedAt = :refundFailedAt,
            r.updatedAt = :updatedAt
        WHERE r.reservationId = :reservationId
    """)
    int recordRefundFailure(
            @Param("reservationId") UUID reservationId,
            @Param("refundFailedAt") Instant refundFailedAt,
            @Param("updatedAt") Instant updatedAt
    );
}
