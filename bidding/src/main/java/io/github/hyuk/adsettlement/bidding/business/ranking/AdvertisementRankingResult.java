package io.github.hyuk.adsettlement.bidding.business.ranking;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;

import java.math.BigDecimal;

public record AdvertisementRankingResult(
        AdvertisementCandidate candidate,
        BigDecimal expectedConversionsPerThousandImpressions,
        BigDecimal expectedEcpm
) {
}
