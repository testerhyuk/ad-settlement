package io.github.hyuk.adsettlement.bidding.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "bidding.frequency")
public record BiddingFrequencyProperties(
        long maxCount,
        Duration window
) {
}
