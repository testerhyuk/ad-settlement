package io.github.hyuk.adsettlement.billing.business;

import io.github.hyuk.adsettlement.billing.business.model.ExpiredReservationInfo;
import io.github.hyuk.adsettlement.billing.business.port.AdvertisementQueryPort;
import io.github.hyuk.adsettlement.billing.business.properties.BillingProperties;
import io.github.hyuk.adsettlement.billing.implement.CpaReservationReader;
import io.github.hyuk.adsettlement.billing.implement.CpaReservationUpdater;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CpaReservationRefundService {
    private final AdvertisementQueryPort advertisementQueryPort;
    private final CpaReservationUpdater cpaReservationUpdater;
    private final CpaReservationReader cpaReservationReader;
    private final BillingProperties billingProperties;

    /**
     * 만료된 CPA 예약 환불
     * - 환불 배치의 Writer가 chunk 단위로 호출한다. chunk 트랜잭션에 참여하므로 chunk 전체가 함께 커밋/롤백된다
     *
     * 1. 예약별 조건부 상태 변경 (RESERVED -> REFUNDED)
     *    - 그 사이 CONFIRMED가 됐거나 이미 환불된 예약은 false가 반환되므로 건너뛴다
     * 2. 실제로 환불된 예약만 광고별로 금액을 합산한다
     * 3. 광고 ID 오름차순으로 광고당 한 번씩 예산을 복구한다
     *    - 예산 행 UPDATE 횟수를 줄이고, 예산 행 락을 트랜잭션 마지막에 잡아 실시간 과금과의 경합을 줄인다
     *    - 락 획득 순서를 고정해 데드락을 예방한다
     *
     * @return 실제로 환불된 예약 수
     */
    @Transactional
    public int refund(List<ExpiredReservationInfo> reservations) {
        Map<Long, BigDecimal> restoreAmountByAdvertisement = new TreeMap<>();
        int refundedCount = 0;

        for (ExpiredReservationInfo reservation : reservations) {
            boolean refunded = cpaReservationUpdater.refundIfReserved(reservation.reservationId());

            if (!refunded) continue;

            restoreAmountByAdvertisement.merge(
                    reservation.advertisementId(),
                    reservation.reservationAmount(),
                    BigDecimal::add
            );
            refundedCount++;
        }

        restoreAmountByAdvertisement.forEach(advertisementQueryPort::restore);

        return refundedCount;
    }

    @Transactional(readOnly = true)
    public List<ExpiredReservationInfo> findExpiredReservations(
            Instant requestTime,
            UUID lastReservationId,
            int size
    ) {
        return cpaReservationReader.findExpiredReservations(
                requestTime,
                lastReservationId,
                size
        );
    }

    /**
     * 환불 실패 기록
     * - 환불 배치의 SkipListener가 건너뛴 예약마다 호출한다
     * - 새 트랜잭션(REQUIRES_NEW)으로 저장한다. 호출되는 시점의 트랜잭션은 이미 롤백 예정이라, 거기 참여하면 기록도 함께 사라진다
     * - 최대 횟수 미만: 횟수만 +1 → 다음 실행에서 다시 시도
     * - 최대 횟수 도달: refundFailedAt 기록 → 이후 배치에서 읽지 않음
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordRefundFailure(UUID reservationId, String errorMessage) {
        Optional<Integer> found = cpaReservationReader.findRefundAttemptCountForUpdate(reservationId);

        // 그 사이 전환으로 확정됐거나 이미 배치에서 빠진 예약
        if (found.isEmpty()) return;

        int attemptCount = found.get() + 1;
        boolean exhausted = attemptCount >= billingProperties.refund().maxAttempts();

        cpaReservationUpdater.recordRefundFailure(reservationId, exhausted);

        if (exhausted) {
            log.error("cpa reservation refund failed. reservationId={}, attemptCount={}, error={}",
                    reservationId, attemptCount, errorMessage);
        } else {
            log.warn("cpa reservation refund failed. reservationId={}, attemptCount={}, error={}",
                    reservationId, attemptCount, errorMessage);
        }
    }
}
