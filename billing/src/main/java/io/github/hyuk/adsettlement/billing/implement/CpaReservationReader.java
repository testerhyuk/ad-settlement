package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.CpaReservationInfo;
import io.github.hyuk.adsettlement.billing.exception.CpaReservationNotFoundException;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservationRepository;
import io.github.hyuk.adsettlement.billing.persistence.projection.ExpiredReservation;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CpaReservationReader {
    private final CpaReservationRepository cpaReservationRepository;

    public CpaReservationInfo findByImpressionIdForUpdate(UUID impressionId) {
        return cpaReservationRepository.findByImpressionIdForUpdate(impressionId)
                .map(reservation -> CpaReservationInfo.from(
                        reservation.getReservationId(),
                        reservation.getAdvertiserId(),
                        reservation.getAdvertisementId(),
                        reservation.getAdvertisementType(),
                        reservation.getImpressionId(),
                        reservation.getReservationAmount(),
                        reservation.getStatus(),
                        reservation.getCreatedAt(),
                        reservation.getExpiresAt(),
                        reservation.getUpdatedAt()
                ))
                .orElseThrow(() -> new CpaReservationNotFoundException("해당 노출의 CPA 예약이 존재하지 않습니다"));
    }

    // 환불 배치 대상 조회
    // - requestTime 이전에 만료된 RESERVED 예약을 lastReservationId 다음부터 size건 읽는다
    // - 결과가 비어 있으면 더 읽을 대상이 없다는 뜻이다
    public List<ExpiredReservation> findExpiredReservations(
            Instant requestTime,
            UUID lastReservationId,
            int size
    ) {
        return cpaReservationRepository.findExpiredReservations(
                requestTime,
                lastReservationId,
                Limit.of(size)
        );
    }
}
