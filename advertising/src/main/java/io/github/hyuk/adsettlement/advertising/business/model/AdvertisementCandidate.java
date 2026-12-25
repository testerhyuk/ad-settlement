package io.github.hyuk.adsettlement.advertising.business.model;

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
    public static AdvertisementCandidate from(
            AdvertisementInfo advertisementInfo,
            List<CreativeInfo> creatives
    ) {
        return new AdvertisementCandidate(
                advertisementInfo.advertisementId(),
                advertisementInfo.advertiserId(),
                advertisementInfo.advertisementName(),
                advertisementInfo.budgetAmount(),
                advertisementInfo.impressionPrice(),
                advertisementInfo.conversionPrice(),
                advertisementInfo.status(),
                advertisementInfo.advertisementType(),
                advertisementInfo.createdAt(),
                advertisementInfo.startedAt(),
                advertisementInfo.expiredAt(),
                advertisementInfo.landingUrl(),
                advertisementInfo.topics(),
                advertisementInfo.averageDailyBudget(),
                creatives
        );
    }
}
