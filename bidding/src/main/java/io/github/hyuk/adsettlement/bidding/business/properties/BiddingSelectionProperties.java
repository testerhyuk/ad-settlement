package io.github.hyuk.adsettlement.bidding.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 광고 선정 기록 설정
 * - validDuration: 광고가 뽑힌 뒤 노출로 인정하는 시간
 */
@ConfigurationProperties(prefix = "bidding.selection")
public record BiddingSelectionProperties(
        Duration validDuration
) {
}
