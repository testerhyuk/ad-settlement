package io.github.hyuk.adsettlement.billing.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.time.Duration;

@ConfigurationProperties(prefix = "billing")
public record BillingProperties(
        Reservation reservation,
        Conversion conversion,
        Refund refund,
        Task task
) {
    /**
     * CPA 선차감 예약 설정
     * - expirationDuration: 예약 생성 후 환불까지의 시간 (단위: 시간)
     */
    public record Reservation(
            Long expirationDuration,
            BigDecimal safetyMultiplier
    ) {
    }

    /**
     * 전환 과금 설정
     * - purchaseMaxBillingCount: PURCHASE 광고의 노출 1건당 최대 전환 과금 횟수
     */
    public record Conversion(
            Integer purchaseMaxBillingCount
    ) {
    }

    /**
     * CPA 예약 환불 배치 설정
     * - fixedDelay: 이전 실행이 끝난 뒤 다음 실행까지의 간격
     * - chunkSize: 한 번에 조회하고 한 트랜잭션으로 처리하는 예약 수
     */
    public record Refund(
            Duration fixedDelay,
            Integer chunkSize,
            Integer maxAttempts
    ) {
    }

    public record Task(
            Duration fixedDelay,
            Duration retryAfter,
            Integer maxAttempts,
            Integer fetchSize
    ){
    }
}
