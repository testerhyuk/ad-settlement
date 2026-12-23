package io.github.hyuk.adsettlement.bidding.implement;

import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementCandidate;
import io.github.hyuk.adsettlement.bidding.business.model.AdvertisementRankingResult;
import io.github.hyuk.adsettlement.bidding.business.properties.BiddingRankingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdvertisementRanker {
    private final BiddingRankingProperties biddingRankingProperties;

    public Optional<AdvertisementRankingResult> rankSystem(
            List<AdvertisementCandidate> candidates,
            SortedSet<String> publisherTopics
    ) {
        List<AdvertisementRankingResult> results = new ArrayList<>();

        for (AdvertisementCandidate candidate : candidates) {
            // 1. 광고 타입으로 예상 전환 수를 가져온다
            BigDecimal expectedConversions = getExpectedConversions(candidate);

            if (expectedConversions == null) {
                log.error("지원하지 않는 광고 타입이라 순위에서 제외됩니다. advertisementId={}, advertisementType={}",
                        candidate.advertisementId(),
                        candidate.advertisementType()
                );

                continue;
            }

            if (isTopicMatched(candidate.topics(), publisherTopics)) {
                // 2. 토픽 일치 시 1.3배 가중치 증가
                expectedConversions = expectedConversions.multiply(
                        biddingRankingProperties.topicMatchMultiplier()
                );
            }

            // 3. 점수(eCPM)를 계산한다
            BigDecimal eCPM = calculateEcpm(
                    candidate.impressionPrice(),
                    candidate.conversionPrice(),
                    expectedConversions
            );

            results.add(new AdvertisementRankingResult(candidate, expectedConversions, eCPM));
        }

        // 4. 점수가 가장 높은 광고를 돌려준다
        return results.stream()
                .max(Comparator.comparing(AdvertisementRankingResult::expectedEcpm));
    }

    private BigDecimal calculateEcpm(
            BigDecimal impressionPrice,
            BigDecimal conversionPrice,
            BigDecimal expectedConversionsPerThousandImpressions
    ) {
        return impressionPrice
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

            default -> null;
        };
    }

    private boolean isTopicMatched(
            SortedSet<String> advertisementTopics,
            SortedSet<String> publisherTopics
    ) {
        for (String topic : advertisementTopics) {
            if (!topic.equals("GENERAL") && publisherTopics.contains(topic)) {
                return true;
            }
        }

        return false;
    }
}