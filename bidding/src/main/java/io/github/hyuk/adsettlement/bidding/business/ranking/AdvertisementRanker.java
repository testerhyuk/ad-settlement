package io.github.hyuk.adsettlement.bidding.business.ranking;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AdvertisementRanker {
    private final BiddingRankingProperties biddingRankingProperties;

    public Optional<AdvertisementCandidate> rankSystem(
            List<AdvertisementCandidate> candidates
    ) {
        return candidates.stream()
                .max(Comparator.comparing(candidate ->
                        calculateEcpm(
                                candidate.impressionPrice(),
                                candidate.conversionPrice(),
                                getExpectedConversions(candidate)
                        )
                ));
    }

    private BigDecimal calculateEcpm(
            BigDecimal impressionPrice,
            BigDecimal conversionPrice,
            BigDecimal expectedConversionsPerThousandImpressions
    ) {
        return impressionPrice.multiply(BigDecimal.valueOf(1000))
                .add(conversionPrice.multiply(
                        expectedConversionsPerThousandImpressions
                ));
    }

    private BigDecimal getExpectedConversions(
            AdvertisementCandidate candidate
    ) {
        return switch (candidate.advertisementType()) {
            case "PURCHASE" ->
                    biddingRankingProperties
                            .purchaseExpectedConversionsPerThousandImpressions();

            case "SIGN_UP", "LEAD" ->
                    biddingRankingProperties
                            .expectedConversionsPerThousandImpressions();

            default -> throw new IllegalArgumentException(
                    "지원하지 않는 광고 유형입니다."
            );
        };
    }
}