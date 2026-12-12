package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.CpaReservationInfo;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservation;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservationRepository;
import io.github.hyuk.adsettlement.billing.persistence.enums.AdvertisementType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CpaReservationAppender {
    private final CpaReservationRepository cpaReservationRepository;

    public void saveCpaReservation(
            Long advertiserId,
            Long advertisementId,
            AdvertisementType advertisementType,
            UUID impressionId,
            BigDecimal reservationAmount,
            Instant expiresAt
    ) {
        CpaReservation reservation = CpaReservation.create(
                advertiserId,
                advertisementId,
                advertisementType,
                impressionId,
                reservationAmount,
                expiresAt
        );

        cpaReservationRepository.save(reservation);
    }

    public boolean updateReservationStatus(UUID reservationId, ReservationStatus status) {
        return cpaReservationRepository.updateStatus(
                reservationId,
                status,
                Instant.now()
        ) == 1;
    }

    // 환불 배치용 조건부 환불 (RESERVED -> REFUNDED)
    // - true: 이번 호출이 환불했다 → 예산을 복구해야 한다
    // - false: 그 사이 CONFIRMED가 됐거나 이미 환불됐다 → 건너뛴다
    public boolean refundIfReserved(UUID reservationId) {
        return cpaReservationRepository.refundIfReserved(
                reservationId,
                Instant.now()
        ) == 1;
    }
}
