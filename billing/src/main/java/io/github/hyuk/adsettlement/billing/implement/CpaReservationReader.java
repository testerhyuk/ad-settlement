package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.CpaReservationInfo;
import io.github.hyuk.adsettlement.billing.exception.CpaReservationNotFoundException;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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
}
