package io.github.hyuk.adsettlement.billing.business.model;

import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;
import io.github.hyuk.adsettlement.billing.persistence.enums.ReservationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BillingDeductionInfo(
        UUID billingId,
        UUID impressionId,
        BillingType billingType,
        BigDecimal billingAmount,
        UUID reservationId,
        BigDecimal reservationAmount,
        ReservationStatus status,
        Instant createdAt,
        Instant expiresAt
) {
    public static BillingDeductionInfo from(BillingInfo billingInfo, CpaReservationInfo cpaReservationInfo) {
        return new BillingDeductionInfo(
                billingInfo.billingId(),
                billingInfo.impressionId(),
                billingInfo.billingType(),
                billingInfo.billingAmount(),
                cpaReservationInfo.reservationId(),
                cpaReservationInfo.reservationAmount(),
                cpaReservationInfo.status(),
                cpaReservationInfo.createdAt(),
                cpaReservationInfo.expiresAt()
        );
    }
}
