package io.github.hyuk.adsettlement.billing.persistence.projection;

import java.math.BigDecimal;

public interface AdvertisementSpendSum {
    Long getAdvertisementId();

    BigDecimal getToday();

    BigDecimal getThisMonth();
}
