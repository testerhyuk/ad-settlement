package io.github.hyuk.adsettlement.advertising.business.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.SortedSet;

public record AdvertisementInfo(
        Long advertisementId,
        Long advertiserId,
        String advertisementName,
        BigDecimal budgetAmount,
        BigDecimal averageDailyBudget,
        BigDecimal impressionPrice,
        BigDecimal conversionPrice,
        String status,
        String advertisementType,
        Instant createdAt,
        Instant startedAt,
        Instant expiredAt,
        String landingUrl,
        SortedSet<String> topics,
        SortedSet<String> categories
) {
}
