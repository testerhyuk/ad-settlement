package io.github.hyuk.adsettlement.advertising.presentation.dto;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementDetailResponseModel;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.SortedSet;

public record AdvertisementDetailResponse(
        Long advertisementId,
        Long advertiserId,
        String advertiserName,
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
        SortedSet<String> categories,
        List<CreativeResponse> creatives
) {
    public static AdvertisementDetailResponse from(AdvertisementDetailResponseModel advertisement) {
        return new AdvertisementDetailResponse(
                advertisement.advertisementId(),
                advertisement.advertiserId(),
                advertisement.advertiserName(),
                advertisement.advertisementName(),
                advertisement.budgetAmount(),
                advertisement.impressionPrice(),
                advertisement.conversionPrice(),
                advertisement.status(),
                advertisement.advertisementType(),
                advertisement.createdAt(),
                advertisement.startedAt(),
                advertisement.expiredAt(),
                advertisement.landingUrl(),
                advertisement.categories(),
                advertisement.creatives().stream()
                        .map(CreativeResponse::from)
                        .toList()
        );
    }
}
