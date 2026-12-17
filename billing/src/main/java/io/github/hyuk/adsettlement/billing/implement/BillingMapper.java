package io.github.hyuk.adsettlement.billing.implement;

import io.github.hyuk.adsettlement.billing.business.model.BillingInfo;
import io.github.hyuk.adsettlement.billing.persistence.Billing;

final class BillingMapper {
    private BillingMapper() {}

    static BillingInfo toInfo(Billing billing) {
        return new BillingInfo(
                billing.getBillingId(),
                billing.getAdvertiserId(),
                billing.getAdvertisementId(),
                billing.getImpressionId(),
                billing.getConversionId(),
                billing.getBillingType().name(),
                billing.getBillingAmount(),
                billing.getCreatedAt()
        );
    }
}
