package io.github.hyuk.adsettlement.billing.business.model;

import java.math.BigDecimal;
import java.util.UUID;

public record ExpiredReservationInfo(
        UUID reservationId,
        Long advertisementId,
        BigDecimal reservationAmount
) {
}
