package io.github.hyuk.adsettlement.bidding.presentation.dto;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;

import java.math.BigDecimal;
import java.time.Instant;

public record BiddingResponse(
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
        Instant expiredAt
) {
    public static BiddingResponse from(AdvertisementCandidate candidate) {
        return new BiddingResponse(
                candidate.advertisementId(),
                candidate.advertiserId(),
                candidate.advertisementName(),
                candidate.budgetAmount(),
                candidate.impressionPrice(),
                candidate.conversionPrice(),
                candidate.status(),
                candidate.advertisementType(),
                candidate.createdAt(),
                candidate.startedAt(),
                candidate.expiredAt()
        );
    }
}
