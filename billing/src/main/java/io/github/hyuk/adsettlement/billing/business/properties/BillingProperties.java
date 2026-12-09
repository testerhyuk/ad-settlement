package io.github.hyuk.adsettlement.billing.business.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "billing")
public record BillingProperties(
        Reservation reservation,
        Conversion conversion
) {
    /**
     * CPA 선차감 예약 설정
     * - expirationDuration: 예약 생성 후 환불까지의 시간 (단위: 시간)
     */
    public record Reservation(
            Long expirationDuration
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
}
