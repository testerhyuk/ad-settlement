package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.CpaReservationInfo;
import io.github.hyuk.adsettlement.billing.business.model.ExpiredReservationInfo;
import io.github.hyuk.adsettlement.billing.exception.CpaReservationNotFoundException;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservation;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservationRepository;
import io.github.hyuk.adsettlement.billing.persistence.projection.ExpiredReservation;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CpaReservationReader {
    private final CpaReservationRepository cpaReservationRepository;

    public CpaReservationInfo findByImpressionIdForUpdate(UUID impressionId) {
        return cpaReservationRepository.findByImpressionIdForUpdate(impressionId)
                .map(CpaReservationMapper::toInfo)
                .orElseThrow(() -> new CpaReservationNotFoundException(
                        "해당 노출의 CPA 예약이 존재하지 않습니다."
                        + " impressionId: " + impressionId
                ));
    }

    // 환불 배치 대상 조회
    // - requestTime 이전에 만료된 RESERVED 예약을 lastReservationId 다음부터 size건 읽는다
    // - 결과가 비어 있으면 더 읽을 대상이 없다는 뜻이다
    public List<ExpiredReservationInfo> findExpiredReservations(
            Instant requestTime,
            UUID lastReservationId,
            int size
    ) {
        List<ExpiredReservation> expiredReservations = cpaReservationRepository.findExpiredReservations(
                requestTime,
                lastReservationId,
                Limit.of(size)
        );

        return expiredReservations.stream()
                .map(CpaReservationMapper::toInfo)
                .toList();
    }

    // 환불 실패 기록용 조회
    // - 아직 RESERVED이고 배치에서 빠지지 않은 예약의 현재 실패 횟수를 락을 걸고 읽는다
    // - 비어 있으면 그 사이 전환으로 확정됐거나 이미 배치에서 빠진 예약이다
    public Optional<Integer> findRefundAttemptCountForUpdate(UUID reservationId) {
        return cpaReservationRepository.findRefundTargetForUpdate(reservationId)
                .map(CpaReservation::getRefundAttemptCount);
    }
}
