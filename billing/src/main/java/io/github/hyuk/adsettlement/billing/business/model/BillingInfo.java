package io.github.hyuk.adsettlement.billing.business.model;

import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BillingInfo(
        UUID billingId,
        Long advertiserId,
        UUID impressionId,
        UUID conversionId,
        BillingType billingType,
        BigDecimal billingAmount,
        Instant createdAt
) {
}
