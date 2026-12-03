package io.github.hyuk.adsettlement.bidding.business.model;

import java.math.BigDecimal;
import java.time.Instant;

public record AdvertisementCandidate(
        Long advertisementId,
        Long advertiserId,
        String advertisementName,
        BigDecimal budgetAmount,
        BigDecimal impressionPrice,
        BigDecimal conversionPrice,
        String status,
        String advertisementType,
        Instant createdAt,
        Instant startedAt,
        Instant expiredAt,
        String landingUrl
) {
}