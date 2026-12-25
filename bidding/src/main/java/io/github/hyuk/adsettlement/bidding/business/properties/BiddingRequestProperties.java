package io.github.hyuk.adsettlement.bidding.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 광고 요청 설정
 * - maxPlacements: 요청 하나에 담을 수 있는 최대 지면 수
 */
@ConfigurationProperties(prefix = "bidding.request")
public record BiddingRequestProperties(
        int maxPlacements
) {
}
