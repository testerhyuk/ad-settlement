package io.github.hyuk.adsettlement.bidding.business.model;

import java.math.BigDecimal;

public record AdvertisementSpend(
        BigDecimal today,
        BigDecimal thisMonth
) {
}
