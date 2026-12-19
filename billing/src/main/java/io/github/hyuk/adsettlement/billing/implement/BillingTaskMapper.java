package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.BillingTaskInfo;
import io.github.hyuk.adsettlement.billing.persistence.BillingTask;
import io.github.hyuk.adsettlement.billing.persistence.enums.BillingType;

final class BillingTaskMapper {
    private BillingTaskMapper() {}

    static BillingTaskInfo toInfo(BillingTask billingTask) {
        return new BillingTaskInfo(
                billingTask.getTaskId(),
                billingTask.getImpressionId(),
                billingTask.getConversionId(),
                billingTask.getAttemptCount(),
                billingTask.getBillingType() == BillingType.CPA
        );
    }
}
