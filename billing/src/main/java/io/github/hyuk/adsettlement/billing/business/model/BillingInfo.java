package io.github.hyuk.adsettlement.billing.business.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BillingInfo(
        UUID billingId,
        Long advertiserId,
        Long advertisementId,
        UUID impressionId,
        UUID conversionId,
        String billingType,
        BigDecimal billingAmount,
        Instant createdAt
) {
}
