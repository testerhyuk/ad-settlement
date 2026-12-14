package io.github.hyuk.adsettlement.advertising.business.model;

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
    public static AdvertisementCandidate from(AdvertisementInfo advertisementInfo) {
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
                advertisementInfo.landingUrl()
        );
    }
}
