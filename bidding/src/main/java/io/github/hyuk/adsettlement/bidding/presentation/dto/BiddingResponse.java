package io.github.hyuk.adsettlement.bidding.presentation.dto;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementSelectionResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BiddingResponse(
        UUID adSelectionId,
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

    public static BiddingResponse from(
            AdvertisementSelectionResult result
    ) {
        AdvertisementCandidate candidate = result.candidate();

        return new BiddingResponse(
                result.adSelectionId(),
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
                candidate.expiredAt(),
                candidate.landingUrl()
        );
    }
}