package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.CpaReservationInfo;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservation;
import io.github.hyuk.adsettlement.billing.persistence.CpaReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CpaReservationAppender {
    private final CpaReservationRepository cpaReservationRepository;

    public CpaReservationInfo saveCpaReservation(
            Long advertiserId,
            UUID impressionId,
            BigDecimal reservationAmount,
            Instant expiresAt
    ) {
        CpaReservation reservation = CpaReservation.create(
                advertiserId,
                impressionId,
                reservationAmount,
                expiresAt
        );

        CpaReservation savedReservation = cpaReservationRepository.save(reservation);

        return new CpaReservationInfo(
                savedReservation.getReservationId(),
                savedReservation.getAdvertiserId(),
                savedReservation.getImpressionId(),
                savedReservation.getReservationAmount(),
                savedReservation.getStatus(),
                savedReservation.getCreatedAt(),
                savedReservation.getExpiresAt(),
                savedReservation.getUpdatedAt()
        );
    }
}
