package io.github.hyuk.adsettlement.billing.business.model;

import io.github.hyuk.adsettlement.billing.persistence.enums.AdvertisementType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CpaReservationInfo(
        UUID reservationId,
        Long advertiserId,
        Long advertisementId,
        AdvertisementType advertisementType,
        UUID impressionId,
        BigDecimal reservationAmount,
        ReservationStatus status,
        Instant createdAt,
        Instant expiresAt,
        Instant updatedAt
) {
    public static CpaReservationInfo from(
            UUID reservationId,
            Long advertiserId,
            Long advertisementId,
            AdvertisementType advertisementType,
            UUID impressionId,
            BigDecimal reservationAmount,
            ReservationStatus status,
            Instant createdAt,
            Instant expiresAt,
            Instant updatedAt
    ) {
        return new CpaReservationInfo(
                reservationId,
                advertiserId,
                advertisementId,
                advertisementType,
                impressionId,
                reservationAmount,
                status,
                createdAt,
                expiresAt,
                updatedAt
        );
    }
}
