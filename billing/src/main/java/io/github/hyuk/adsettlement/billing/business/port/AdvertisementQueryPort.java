package io.github.hyuk.adsettlement.billing.business.port;

import java.math.BigDecimal;

public interface AdvertisementQueryPort {
    Long getAdvertiserId(Long advertisementId);

    int deduct(Long advertisementId, BigDecimal budgetAmount);
}
