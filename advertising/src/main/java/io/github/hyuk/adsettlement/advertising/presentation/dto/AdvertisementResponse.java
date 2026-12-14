package io.github.hyuk.adsettlement.advertising.presentation.dto;

import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementResponseModel;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.SortedSet;

public record AdvertisementResponse(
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
        SortedSet<String> categories
) {
    public static AdvertisementResponse from(AdvertisementResponseModel advertisement) {
        return new AdvertisementResponse(
                advertisement.advertisementId(),
                advertisement.advertiserId(),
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
                advertisement.categories()
        );
    }
}
