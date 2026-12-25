package io.github.hyuk.adsettlement.advertising.business.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.SortedSet;

public record AdvertisementResponseModel(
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
    public static AdvertisementResponseModel from(AdvertisementInfo advertisementInfo) {
        return new AdvertisementResponseModel(
                advertisementInfo.advertisementId(),
                advertisementInfo.advertiserId(),
                advertisementInfo.advertisementName(),
                advertisementInfo.budgetAmount(),
                advertisementInfo.averageDailyBudget(),
                advertisementInfo.impressionPrice(),
                advertisementInfo.conversionPrice(),
                advertisementInfo.status(),
                advertisementInfo.advertisementType(),
                advertisementInfo.createdAt(),
                advertisementInfo.startedAt(),
                advertisementInfo.expiredAt(),
                advertisementInfo.landingUrl(),
                advertisementInfo.topics(),
                advertisementInfo.categories()
        );
    }
}
