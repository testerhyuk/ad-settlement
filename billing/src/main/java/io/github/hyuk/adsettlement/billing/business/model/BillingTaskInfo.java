package io.github.hyuk.adsettlement.billing.business.model;

import java.util.UUID;

public record BillingTaskInfo(
        UUID taskId,
        UUID impressionId,
        UUID conversionId,
        Integer attemptCount,
        boolean cpa
) {
}
