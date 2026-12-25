package io.github.hyuk.adsettlement.billing.business.model;

import java.math.BigDecimal;

public record AdvertisementSpend(
        Long advertisementId,
        BigDecimal today,
        BigDecimal thisMonth
) {
}
