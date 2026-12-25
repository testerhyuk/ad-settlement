package io.github.hyuk.adsettlement.bidding.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.List;

@ConfigurationProperties(prefix = "bidding.pacing")
public record BiddingPacingProperties(
        ZoneId zone,
        BigDecimal dailyLimitMultiplier,
        BigDecimal monthlyLimitMultiplier,
        BigDecimal maxThrottleRate,
        List<BigDecimal> hourlyWeights
) {
    public BiddingPacingProperties {
        if (hourlyWeights.size() != 24) {
            throw new IllegalArgumentException("시간별 비중은 0시부터 23시까지 총 24개여야 합니다."
                    + " 현재 hourly-weights 개수 : " + hourlyWeights.size()
            );
        }
    }
}
