package io.github.hyuk.adsettlement.bidding.business.model;

import java.math.BigDecimal;

public record AdvertisementRankingResult(
        AdvertisementCandidate candidate,
        BigDecimal expectedConversionsPerThousandImpressions,
        BigDecimal expectedEcpm
) {
}
