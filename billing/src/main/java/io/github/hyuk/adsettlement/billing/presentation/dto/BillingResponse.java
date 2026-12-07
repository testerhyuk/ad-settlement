package io.github.hyuk.adsettlement.billing.presentation.dto;

import io.github.hyuk.adsettlement.billing.business.model.BillingDeductionInfo;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BillingResponse(
        UUID billingId,
        UUID impressionId,
        String billingType,
        BigDecimal billingAmount,
        UUID reservationId,
        BigDecimal reservationAmount,
        String status,
        Instant createdAt,
        Instant expiresAt
) {
    public static BillingResponse from(BillingDeductionInfo billingDeductionInfo) {
        return new BillingResponse(
                billingDeductionInfo.billingId(),
                billingDeductionInfo.impressionId(),
                billingDeductionInfo.billingType().name(),
                billingDeductionInfo.billingAmount(),
                billingDeductionInfo.reservationId(),
                billingDeductionInfo.reservationAmount(),
                billingDeductionInfo.status().name(),
                billingDeductionInfo.createdAt(),
                billingDeductionInfo.expiresAt()
        );
    }
}
