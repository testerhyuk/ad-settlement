package io.github.hyuk.adsettlement.advertising.business.model;

import io.github.hyuk.adsettlement.advertising.persistence.Advertisement;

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
    public static AdvertisementCandidate from(Advertisement advertisement) {
        return new AdvertisementCandidate(
                advertisement.getAdvertisementId(),
                advertisement.getAdvertiser().getAdvertiserId(),
                advertisement.getAdvertisementName(),
                advertisement.getBudgetAmount(),
                advertisement.getImpressionPrice(),
                advertisement.getConversionPrice(),
                advertisement.getStatus().name(),
                advertisement.getAdvertisementType().name(),
                advertisement.getCreatedAt(),
                advertisement.getStartedAt(),
                advertisement.getExpiredAt(),
                advertisement.getLandingUrl()
        );
    }
}