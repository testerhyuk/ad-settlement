package io.github.hyuk.adsettlement.advertising.business.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;

public record AdvertisementDetailResponseModel(
        Long advertisementId,
        Long advertiserId,
        String advertiserName,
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
        SortedSet<String> categories,
        List<CreativeResponseModel> creatives
) {
    public static AdvertisementDetailResponseModel from(
            AdvertisementInfo advertisementInfo,
            AdvertiserInfo advertiserInfo,
            List<CreativeInfo> creativeInfoList
    ) {
        return new AdvertisementDetailResponseModel(
                advertisementInfo.advertisementId(),
                advertisementInfo.advertiserId(),
                advertiserInfo.advertiserName(),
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
                advertisementInfo.categories(),
                creativeInfoList.stream()
                        .map(CreativeResponseModel::from)
                        .toList()
        );
    }
}
