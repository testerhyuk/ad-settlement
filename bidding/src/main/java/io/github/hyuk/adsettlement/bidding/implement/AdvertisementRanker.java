package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingRankingProperties;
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

    public Optional<AdvertisementRankingResult> rankSystem(
            List<AdvertisementCandidate> candidates
    ) {
        return candidates.stream()
                .map(candidate -> {
                    BigDecimal expectedConversions =
                            getExpectedConversions(candidate);

                    BigDecimal expectedEcpm = calculateEcpm(
                            candidate.impressionPrice(),
                            candidate.conversionPrice(),
                            expectedConversions
                    );

                    return new AdvertisementRankingResult(
                            candidate,
                            expectedConversions,
                            expectedEcpm
                    );
                })
                .max(Comparator.comparing(
                        AdvertisementRankingResult::expectedEcpm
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