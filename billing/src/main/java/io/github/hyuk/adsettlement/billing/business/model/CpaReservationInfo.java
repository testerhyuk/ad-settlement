package io.github.hyuk.adsettlement.billing.business.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CpaReservationInfo(
        UUID reservationId,
        Long advertiserId,
        Long advertisementId,
        UUID impressionId,
        BigDecimal reservationAmount,
        boolean reserved,
        boolean refunded,
        boolean confirmed,
        boolean purchase,
        Instant createdAt,
        Instant expiresAt,
        Instant updatedAt,
        BigDecimal conversionPrice
) {
}
