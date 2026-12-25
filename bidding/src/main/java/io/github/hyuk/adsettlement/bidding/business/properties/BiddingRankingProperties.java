package io.github.hyuk.adsettlement.bidding.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "bidding.ranking")
public record BiddingRankingProperties(
        BigDecimal expectedConversionsPerThousandImpressions,
        BigDecimal purchaseExpectedConversionsPerThousandImpressions,
        BigDecimal topicMatchMultiplier
) {
}