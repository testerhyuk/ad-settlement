package io.github.hyuk.adsettlement.bidding.business.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;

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
        String landingUrl,
        SortedSet<String> topics,
        BigDecimal averageDailyBudget,
        List<CreativeInfo> creatives
) {
    public record CreativeInfo(
            Long creativeId,
            String format,
            String size,
            String imageUrl
    ) {
    }
}